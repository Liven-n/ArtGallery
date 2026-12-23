package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class TestDao {

    // Получить вопросы для теста (БЕЗ правильных ответов!)
    public List<Question> getQuestions(int testId) {
        List<Question> list = new ArrayList<>();
        String sql = "SELECT id, text, option_a, option_b, option_c, option_d FROM questions WHERE test_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, testId);
            ResultSet rs = ps.executeQuery();
            
            while (rs.next()) {
                Question q = new Question();
                q.setId(rs.getInt("id"));
                q.setText(rs.getString("text"));
                q.setOptionA(rs.getString("option_a"));
                q.setOptionB(rs.getString("option_b"));
                q.setOptionC(rs.getString("option_c"));
                q.setOptionD(rs.getString("option_d"));
                list.add(q);
            }
        } catch (Exception e) { 
            e.printStackTrace(); 
        }
        return list;
    }

    // Проверить ответы и сохранить результат
    public int[] submitTest(int userId, int testId, Map<Integer, String> userAnswers) {
        int score = 0;
        int maxScore = 0;
        String sql = "SELECT id, correct_option, points FROM questions WHERE test_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, testId);
            ResultSet rs = ps.executeQuery();
            
            while (rs.next()) {
                int qId = rs.getInt("id");
                String correct = rs.getString("correct_option");
                int points = rs.getInt("points");
                maxScore += points;
                
                if (userAnswers.containsKey(qId) && userAnswers.get(qId).equals(correct)) {
                    score += points;
                }
            }
            
            String insertAttempt = "INSERT INTO attempts (user_id, test_id, score, max_score, finished_at) VALUES (?, ?, ?, ?, NOW())";
            try (PreparedStatement insertPs = conn.prepareStatement(insertAttempt)) {
                insertPs.setInt(1, userId);
                insertPs.setInt(2, testId);
                insertPs.setInt(3, score);
                insertPs.setInt(4, maxScore);
                insertPs.executeUpdate();
            }
            
        } catch (Exception e) { 
            throw new RuntimeException("Не удалось сохранить результат теста", e);
        }
        return new int[]{score, maxScore};
    }

    // БП 5: Автогенерация теста (теперь с разными шаблонами)
    public int generateAutoTest(int creatorId, int questionCount) {
        int newTestId = -1;
        
        try (Connection conn = DBConnection.getConnection()) {
            // 1. Создаем сам тест
            String createTestSql = "INSERT INTO tests (title, description, created_by, is_auto_generated) VALUES (?, ?, ?, true)";
            try (PreparedStatement ps = conn.prepareStatement(createTestSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "Автотест по картинам");
                ps.setString(2, "Тест сгенерирован автоматически");
                ps.setInt(3, creatorId);
                ps.executeUpdate();
                
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    newTestId = rs.getInt(1);
                }
            }
            
            if (newTestId == -1) return -1;

            // 2. Выбираем N случайных картин
            String selectPaintings = "SELECT p.id, p.title, p.genre, p.year_created, a.name AS artist_name " +
                                     "FROM paintings p JOIN artists a ON p.artist_id = a.id ORDER BY RAND() LIMIT ?";
            
            List<Integer> paintingIds = new ArrayList<>();
            List<String> titles = new ArrayList<>();
            List<String> artistNames = new ArrayList<>();
            List<String> genres = new ArrayList<>();
            List<Integer> years = new ArrayList<>();
            
            try (PreparedStatement ps = conn.prepareStatement(selectPaintings)) {
                ps.setInt(1, questionCount);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    paintingIds.add(rs.getInt("id"));
                    titles.add(rs.getString("title"));
                    artistNames.add(rs.getString("artist_name"));
                    genres.add(rs.getString("genre"));
                    years.add(rs.getInt("year_created"));
                }
            }

            String insertQuestion = "INSERT INTO questions (test_id, painting_id, text, option_a, option_b, option_c, option_d, correct_option, points) " +
                                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)";
            Random random = new Random();
            
            for (int i = 0; i < paintingIds.size(); i++) {
                int templateType = random.nextInt(3); // 0 - Год, 1 - Автор, 2 - Жанр
                String questionText = "";
                List<String> options = new ArrayList<>();
                String correctAnswer = "";

                switch (templateType) {
                    case 0: // Год
                        questionText = "В каком году была написана картина \"" + titles.get(i) + "\"?";
                        correctAnswer = String.valueOf(years.get(i));
                        options.add(correctAnswer);
                        while (options.size() < 4) {
                            int fakeYear = years.get(i) + random.nextInt(41) - 20;
                            if (!options.contains(String.valueOf(fakeYear))) options.add(String.valueOf(fakeYear));
                        }
                        break;
                    case 1: // Автор
                        questionText = "Кто написал картину \"" + titles.get(i) + "\"?";
                        correctAnswer = artistNames.get(i);
                        options.add(correctAnswer);
                        String sqlArtist = "SELECT name FROM artists WHERE name != ? ORDER BY RAND() LIMIT 3";
                        try (PreparedStatement ps = conn.prepareStatement(sqlArtist)) {
                            ps.setString(1, correctAnswer);
                            ResultSet rs = ps.executeQuery();
                            while (rs.next()) options.add(rs.getString("name"));
                        }
                        break;
                    case 2: // Жанр
                        questionText = "К какому жанру относится картина \"" + titles.get(i) + "\"?";
                        correctAnswer = genres.get(i);
                        options.add(correctAnswer);
                        String sqlGenre = "SELECT DISTINCT genre FROM paintings WHERE genre != ? ORDER BY RAND() LIMIT 3";
                        try (PreparedStatement ps = conn.prepareStatement(sqlGenre)) {
                            ps.setString(1, correctAnswer);
                            ResultSet rs = ps.executeQuery();
                            while (rs.next()) options.add(rs.getString("genre"));
                        }
                        break;
                }

                // Если вариантов меньше 4, добавляем заглушки
                while (options.size() < 4) {
                    options.add("Нет верного варианта " + options.size());
                }

                // Перемешиваем и находим правильную букву
                Collections.shuffle(options);
                String correctLetter = "A";
                if (options.get(1).equals(correctAnswer)) correctLetter = "B";
                else if (options.get(2).equals(correctAnswer)) correctLetter = "C";
                else if (options.get(3).equals(correctAnswer)) correctLetter = "D";

                try (PreparedStatement ps = conn.prepareStatement(insertQuestion)) {
                    ps.setInt(1, newTestId);
                    ps.setInt(2, paintingIds.get(i));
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