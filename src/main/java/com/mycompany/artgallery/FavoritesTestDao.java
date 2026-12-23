package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FavoritesTestDao {

    private static final Pattern PLACEHOLDER_PATTERN =
            Pattern.compile("^(вариант\\s*\\d+|это известная картина\\.?)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern LEADING_ARTIST_WITH_DASH =
            Pattern.compile("(?iu)^(?:художник\\s+)?[А-ЯЁ][а-яё-]+(?:\\s+[А-ЯЁ][а-яё-]+){1,2}\\s*(?:\\([^)]*\\))?\\s*[—–-]\\s*");

    private static String stripHtml(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return html
                .replaceAll("(?i)<br\\s*/?>", " ")
                .replaceAll("(?i)</p>|</div>|</li>", " ")
                .replaceAll("<[^>]+>", " ")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static String extractSection(String plainText, String marker) {
        int idx = plainText.indexOf(marker);
        if (idx == -1) {
            return null;
        }
        String sub = plainText.substring(idx + marker.length()).trim();
        int nextIdx = -1;
        for (String next : List.of("Об авторе:", "История создания:", "Интересный факт:")) {
            int pos = sub.indexOf(next);
            if (pos != -1 && (nextIdx == -1 || pos < nextIdx)) {
                nextIdx = pos;
            }
        }
        if (nextIdx != -1) {
            sub = sub.substring(0, nextIdx).trim();
        }
        return sub.isEmpty() ? null : sub;
    }

    private static String ensureSentenceEnd(String text) {
        String s = text.trim();
        if (s.isEmpty()) {
            return "";
        }
        if (!s.endsWith(".") && !s.endsWith("!") && !s.endsWith("?")) {
            s = s + ".";
        }
        return s;
    }

    private static String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String firstSentence(String text) {
        String cleaned = stripHtml(text);
        if (cleaned.isEmpty()) {
            return "";
        }
        Matcher m = Pattern.compile(".*?[.!?](?=\\s|$)").matcher(cleaned);
        String sentence = m.find() ? m.group().trim() : cleaned;
        sentence = ensureSentenceEnd(sentence);
        return sentence.length() > 180 ? sentence.substring(0, 177).trim() + "..." : sentence;
    }

    private static String formatYears(Integer birthYear, Integer deathYear) {
        if (birthYear == null && deathYear == null) {
            return "";
        }
        String b = birthYear != null ? String.valueOf(birthYear) : "?";
        String d = deathYear != null ? String.valueOf(deathYear) : "н. в.";
        return b + "–" + d;
    }

    private static String stripArtistName(String statement, String artistName) {
        if (statement == null || statement.isBlank()) {
            return "";
        }
        String s = statement.trim();

        if (artistName != null && !artistName.isBlank()) {
            String quoted = Pattern.quote(artistName.trim());
            s = s.replaceFirst("(?iu)^" + quoted + "\\s*(?:\\([^)]*\\))?\\s*[—–-]\\s*", "");
            s = s.replaceFirst("(?iu)^художник\\s+" + quoted + "\\s*(?:\\([^)]*\\))?\\s*[—–-]\\s*", "");
            s = s.replaceFirst("(?iu)^" + quoted + "\\.?$", "");
        }

        s = LEADING_ARTIST_WITH_DASH.matcher(s).replaceFirst("");
        s = s.trim();

        if (s.isEmpty()) {
            return "";
        }
        return ensureSentenceEnd(capitalizeFirst(s));
    }

    private static String buildArtistFactOnly(
            String artistName,
            Integer birthYear,
            Integer deathYear,
            String bio,
            String paintingDescription
    ) {
        String cleanBio = stripHtml(bio);
        if (!cleanBio.isEmpty()) {
            String fact = stripArtistName(firstSentence(cleanBio), artistName);
            if (!fact.isBlank() && !isSameAsArtistName(fact, artistName)) {
                return fact;
            }
        }

        String authorSection = extractSection(stripHtml(paintingDescription), "Об авторе:");
        if (authorSection != null && !authorSection.isBlank()) {
            String fact = stripArtistName(firstSentence(authorSection), artistName);
            if (!fact.isBlank() && !isSameAsArtistName(fact, artistName)) {
                return fact;
            }
        }

        String years = formatYears(birthYear, deathYear);
        if (!years.isEmpty()) {
            return "Годы жизни — " + years + ".";
        }
        return "";
    }

    private static String firstFact(String description, String title, String artistName, int yearCreated, String genre) {
        String plain = stripHtml(description);
        String fact = extractSection(plain, "Интересный факт:");
        if (fact != null && !fact.isBlank()) {
            return firstSentence(fact);
        }
        String history = extractSection(plain, "История создания:");
        if (history != null && !history.isBlank()) {
            return firstSentence(history);
        }
        String author = extractSection(plain, "Об авторе:");
        if (author != null && !author.isBlank()) {
            return firstSentence(author);
        }
        String safeGenre = (genre == null || genre.isBlank()) ? "живопись" : genre.toLowerCase(Locale.ROOT);
        return "Полотно «" + title + "» (" + artistName + ", " + yearCreated + ") относится к жанру «" + safeGenre + "».";
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("[«»\"'.,!?;:—–-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static boolean isSameAsArtistName(String candidate, String artistName) {
        if (artistName == null || artistName.isBlank()) {
            return false;
        }
        return normalize(candidate).equals(normalize(artistName));
    }

    private static boolean isValidOption(String candidate, String correctAnswer, Set<String> existing) {
        String cleaned = stripHtml(candidate);
        if (cleaned.isEmpty() || PLACEHOLDER_PATTERN.matcher(cleaned).matches()) {
            return false;
        }
        String norm = normalize(cleaned);
        if (norm.equals(normalize(correctAnswer))) {
            return false;
        }
        for (String item : existing) {
            if (normalize(item).equals(norm)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidArtistOption(
            String candidate,
            String correctAnswer,
            Set<String> existing,
            List<String> allArtistNames
    ) {
        if (!isValidOption(candidate, correctAnswer, existing)) {
            return false;
        }
        for (String name : allArtistNames) {
            if (isSameAsArtistName(candidate, name)) {
                return false;
            }
        }
        return true;
    }

    public int generateFavoritesTest(int userId) {
        int newTestId = -1;

        try (Connection conn = DBConnection.getConnection()) {
            List<Integer> favPaintingIds = new ArrayList<>();
            String sqlFav = "SELECT painting_id FROM favorites WHERE user_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlFav)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        favPaintingIds.add(rs.getInt("painting_id"));
                    }
                }
            }

            if (favPaintingIds.isEmpty()) {
                return -1;
            }

            List<String> allArtistNames = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("SELECT name FROM artists WHERE name IS NOT NULL");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    allArtistNames.add(rs.getString("name"));
                }
            }

            String createTestSql =
                    "INSERT INTO tests (title, description, created_by, is_auto_generated) VALUES (?, ?, ?, true)";
            try (PreparedStatement ps = conn.prepareStatement(createTestSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "Тест по избранным картинам");
                ps.setString(2, "Тест на основе избранных картин пользователя");
                ps.setInt(3, userId);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        newTestId = rs.getInt(1);
                    }
                }
            }

            if (newTestId == -1) {
                return -1;
            }

            List<Integer> questionPaintingIds = new ArrayList<>();
            if (favPaintingIds.size() >= 5) {
                Collections.shuffle(favPaintingIds);
                questionPaintingIds.addAll(favPaintingIds.subList(0, 5));
            } else {
                questionPaintingIds.addAll(favPaintingIds);
                String sqlRandom =
                        "SELECT id FROM paintings WHERE id NOT IN (SELECT painting_id FROM favorites WHERE user_id = ?) "
                        + "ORDER BY RAND() LIMIT ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlRandom)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, 5 - questionPaintingIds.size());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            questionPaintingIds.add(rs.getInt("id"));
                        }
                    }
                }
            }

            Random random = new Random();
            String insertQuestion =
                    "INSERT INTO questions (test_id, painting_id, text, option_a, option_b, option_c, option_d, correct_option, points) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)";

            for (int paintingId : questionPaintingIds) {
                int chance = random.nextInt(100);
                int templateType = (chance < 60) ? ((chance % 2 == 0) ? 3 : 4) : random.nextInt(3);

                String title = "Без названия";
                int yearCreated = 1900;
                int artistId = 0;
                String artistName = "Неизвестный художник";
                Integer birthYear = null;
                Integer deathYear = null;
                String artistBio = "";
                String genre = "Неизвестный жанр";
                String description = "";

                String sqlInfo =
                        "SELECT p.title, p.year_created, p.genre, p.description, p.artist_id, "
                        + "a.name AS artist_name, a.birth_year, a.death_year, a.bio "
                        + "FROM paintings p LEFT JOIN artists a ON p.artist_id = a.id WHERE p.id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlInfo)) {
                    ps.setInt(1, paintingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            if (rs.getString("title") != null) title = rs.getString("title");
                            if (rs.getObject("year_created") != null) yearCreated = rs.getInt("year_created");
                            if (rs.getString("genre") != null) genre = rs.getString("genre");
                            if (rs.getString("description") != null) description = rs.getString("description");
                            artistId = rs.getInt("artist_id");
                            if (rs.getString("artist_name") != null) artistName = rs.getString("artist_name");
                            birthYear = (Integer) rs.getObject("birth_year");
                            deathYear = (Integer) rs.getObject("death_year");
                            if (rs.getString("bio") != null) artistBio = rs.getString("bio");
                        }
                    }
                }

                String questionText = "";
                Set<String> uniqueOptions = new LinkedHashSet<>();
                String correctAnswer = "";

                switch (templateType) {
                    case 0 -> {
                        questionText = "В каком году была написана картина \"" + title + "\"?";
                        correctAnswer = String.valueOf(yearCreated);
                        uniqueOptions.add(correctAnswer);
                        int[] deltas = {-15, 12, -24, 21, 9, -7};
                        for (int delta : deltas) {
                            if (uniqueOptions.size() >= 4) break;
                            String fakeYear = String.valueOf(yearCreated + delta);
                            if (isValidOption(fakeYear, correctAnswer, uniqueOptions)) {
                                uniqueOptions.add(fakeYear);
                            }
                        }
                    }
                    case 1 -> {
                        questionText = "Кто написал картину \"" + title + "\"?";
                        correctAnswer = artistName;
                        uniqueOptions.add(correctAnswer);
                        String sqlArtist = "SELECT name FROM artists WHERE name != ? AND name IS NOT NULL ORDER BY RAND() LIMIT 6";
                        try (PreparedStatement ps = conn.prepareStatement(sqlArtist)) {
                            ps.setString(1, artistName);
                            try (ResultSet rs = ps.executeQuery()) {
                                while (rs.next() && uniqueOptions.size() < 4) {
                                    String cand = rs.getString("name");
                                    if (isValidOption(cand, correctAnswer, uniqueOptions)) {
                                        uniqueOptions.add(cand);
                                    }
                                }
                            }
                        }
                        for (String backup : List.of("Михаил Врубель", "Исаак Левитан", "Валентин Серов", "Пьер Огюст Ренуар")) {
                            if (uniqueOptions.size() >= 4) break;
                            if (isValidOption(backup, correctAnswer, uniqueOptions)) {
                                uniqueOptions.add(backup);
                            }
                        }
                    }
                    case 2 -> {
                        questionText = "К какому жанру относится картина \"" + title + "\"?";
                        correctAnswer = genre;
                        uniqueOptions.add(correctAnswer);
                        String sqlGenre = "SELECT DISTINCT genre FROM paintings WHERE genre != ? AND genre IS NOT NULL ORDER BY RAND() LIMIT 6";
                        try (PreparedStatement ps = conn.prepareStatement(sqlGenre)) {
                            ps.setString(1, genre);
                            try (ResultSet rs = ps.executeQuery()) {
                                while (rs.next() && uniqueOptions.size() < 4) {
                                    String cand = rs.getString("genre");
                                    if (isValidOption(cand, correctAnswer, uniqueOptions)) {
                                        uniqueOptions.add(cand);
                                    }
                                }
                            }
                        }
                        for (String backup : List.of("Пейзаж", "Портрет", "Натюрморт", "Абстракция", "Импрессионизм", "Реализм")) {
                            if (uniqueOptions.size() >= 4) break;
                            if (isValidOption(backup, correctAnswer, uniqueOptions)) {
                                uniqueOptions.add(backup);
                            }
                        }
                    }
                    case 3 -> {
                        questionText = "Какое утверждение о картине \"" + title + "\" является верным?";
                        correctAnswer = firstFact(description, title, artistName, yearCreated, genre);
                        uniqueOptions.add(correctAnswer);
                        String sqlOtherDesc =
                                "SELECT p.title, p.year_created, p.genre, p.description, a.name AS artist_name "
                                + "FROM paintings p LEFT JOIN artists a ON p.artist_id = a.id "
                                + "WHERE p.id != ? ORDER BY RAND() LIMIT 8";
                        try (PreparedStatement ps = conn.prepareStatement(sqlOtherDesc)) {
                            ps.setInt(1, paintingId);
                            try (ResultSet rs = ps.executeQuery()) {
                                while (rs.next() && uniqueOptions.size() < 4) {
                                    String cand = firstFact(
                                            rs.getString("description"),
                                            rs.getString("title"),
                                            rs.getString("artist_name"),
                                            rs.getInt("year_created"),
                                            rs.getString("genre")
                                    );
                                    if (isValidOption(cand, correctAnswer, uniqueOptions)) {
                                        uniqueOptions.add(cand);
                                    }
                                }
                            }
                        }
                        int shift = 14;
                        while (uniqueOptions.size() < 4) {
                            String fallback = "Картина написана в " + (yearCreated + shift) + " году в стиле академизма.";
                            if (isValidOption(fallback, correctAnswer, uniqueOptions)) {
                                uniqueOptions.add(fallback);
                            }
                            shift += 13;
                        }
                    }
                    case 4 -> {
                        questionText = "Какое утверждение о художнике \"" + artistName + "\", написавшем картину \"" + title + "\", является верным?";
                        String fact = buildArtistFactOnly(artistName, birthYear, deathYear, artistBio, description);
                        if (fact.isBlank() || isSameAsArtistName(fact, artistName)) {
                            fact = "Автор полотна «" + title + "» (" + yearCreated + ").";
                        }
                        correctAnswer = fact;
                        uniqueOptions.add(correctAnswer);

                        String sqlOtherArtists =
                                "SELECT a.id, a.name, a.birth_year, a.death_year, a.bio, "
                                + "(SELECT p2.description FROM paintings p2 WHERE p2.artist_id = a.id AND p2.description IS NOT NULL LIMIT 1) AS sample_desc "
                                + "FROM artists a WHERE a.id != ? ORDER BY RAND() LIMIT 8";
                        try (PreparedStatement ps = conn.prepareStatement(sqlOtherArtists)) {
                            ps.setInt(1, artistId);
                            try (ResultSet rs = ps.executeQuery()) {
                                while (rs.next() && uniqueOptions.size() < 4) {
                                    String cand = buildArtistFactOnly(
                                            rs.getString("name"),
                                            (Integer) rs.getObject("birth_year"),
                                            (Integer) rs.getObject("death_year"),
                                            rs.getString("bio"),
                                            rs.getString("sample_desc")
                                    );
                                    if (isValidArtistOption(cand, correctAnswer, uniqueOptions, allArtistNames)) {
                                        uniqueOptions.add(cand);
                                    }
                                }
                            }
                        }

                        List<String> backupStatements = List.of(
                                "Работал преимущественно в жанре книжной графики.",
                                "Известен как мастер архитектурного пейзажа XIX века.",
                                "Специализировался на монументальной росписи храмов.",
                                "Писал преимущественно камерные натюрморты."
                        );
                        for (String backup : backupStatements) {
                            if (uniqueOptions.size() >= 4) break;
                            if (isValidArtistOption(backup, correctAnswer, uniqueOptions, allArtistNames)) {
                                uniqueOptions.add(backup);
                            }
                        }
                    }
                }

                List<String> options = new ArrayList<>(uniqueOptions);
                int fallbackYear = yearCreated + 11;
                while (options.size() < 4) {
                    String extra = (templateType == 4)
                            ? "Участвовал в выставках живописи в " + fallbackYear + " году."
                            : "Картина экспонировалась на выставке в " + fallbackYear + " году.";
                    options.add(extra);
                    fallbackYear += 7;
                }
                if (options.size() > 4) {
                    options = new ArrayList<>(options.subList(0, 4));
                }

                Collections.shuffle(options);
                String correctLetter = "A";
                if (normalize(options.get(1)).equals(normalize(correctAnswer))) correctLetter = "B";
                else if (normalize(options.get(2)).equals(normalize(correctAnswer))) correctLetter = "C";
                else if (normalize(options.get(3)).equals(normalize(correctAnswer))) correctLetter = "D";

                try (PreparedStatement ps = conn.prepareStatement(insertQuestion)) {
                    ps.setInt(1, newTestId);
                    ps.setInt(2, paintingId);
                    ps.setString(3, questionText);
                    ps.setString(4, options.get(0));
                    ps.setString(5, options.get(1));
                    ps.setString(6, options.get(2));
                    ps.setString(7, options.get(3));
                    ps.setString(8, correctLetter);
                    ps.executeUpdate();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
        return newTestId;
    }
}
