package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    public int submitTest(int userId, int testId, Map<Integer, String> userAnswers) {
        int score = 0;
        String sql = "SELECT id, correct_option, points FROM questions WHERE test_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, testId);
            ResultSet rs = ps.executeQuery();
            
            while (rs.next()) {
                int qId = rs.getInt("id");
                String correct = rs.getString("correct_option");
                int points = rs.getInt("points");
                
                if (userAnswers.containsKey(qId) && userAnswers.get(qId).equals(correct)) {
                    score += points;
                }
            }
            
            String insertAttempt = "INSERT INTO attempts (user_id, test_id, score, max_score, finished_at) VALUES (?, ?, ?, ?, NOW())";
            try (PreparedStatement insertPs = conn.prepareStatement(insertAttempt)) {
                insertPs.setInt(1, userId);
                insertPs.setInt(2, testId);
                insertPs.setInt(3, score);
                insertPs.setInt(4, 10); // Условный максимум
                insertPs.executeUpdate();
            }
            
        } catch (Exception e) { 
            e.printStackTrace(); 
        }
        return score;
    }

    // БП 5: Автогенерация теста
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

            // 2. Выбираем N случайных картин (Шаг 1 из схемы БП 5)
            String selectPaintings = "SELECT p.id, p.title, a.name AS artist_name FROM paintings p " +
                                     "JOIN artists a ON p.artist_id = a.id ORDER BY RAND() LIMIT ?";
            List<Integer> paintingIds = new ArrayList<>();
            List<String> titles = new ArrayList<>();
            List<String> correctAnswers = new ArrayList<>();
            
            try (PreparedStatement ps = conn.prepareStatement(selectPaintings)) {
                ps.setInt(1, questionCount);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    paintingIds.add(rs.getInt("id"));
                    titles.add(rs.getString("title"));
                    correctAnswers.add(rs.getString("artist_name"));
                }
            }

            // 3. Для каждой картины генерируем вопрос
            String insertQuestion = "INSERT INTO questions (test_id, painting_id, text, option_a, option_b, option_c, option_d, correct_option, points) " +
                                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)";
            
            for (int i = 0; i < paintingIds.size(); i++) {
                String correctArtist = correctAnswers.get(i);
                String questionText = "Кто написал картину \"" + titles.get(i) + "\"?";
                
                // Получаем 3 неверных варианта (другие художники)
                List<String> wrongOptions = new ArrayList<>();
                String wrongSql = "SELECT name FROM artists WHERE name != ? ORDER BY RAND() LIMIT 3";
                try (PreparedStatement ps = conn.prepareStatement(wrongSql)) {
                    ps.setString(1, correctArtist);
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        wrongOptions.add(rs.getString("name"));
                    }
                }
                
                // Если художников мало, добавляем заглушки
                while (wrongOptions.size() < 3) {
                    wrongOptions.add("Неизвестный художник " + (wrongOptions.size() + 1));
                }

                // 4. Перемешиваем варианты (Шаг 4 из схемы БП 5)
                List<String> allOptions = new ArrayList<>(wrongOptions.subList(0, 3));
                allOptions.add(correctArtist);
                Collections.shuffle(allOptions);

                // Находим правильную букву (A, B, C или D)
                String correctLetter = "A";
                if (allOptions.get(1).equals(correctArtist)) correctLetter = "B";
                else if (allOptions.get(2).equals(correctArtist)) correctLetter = "C";
                else if (allOptions.get(3).equals(correctArtist)) correctLetter = "D";

                // Сохраняем вопрос в БД (INSERT)
                try (PreparedStatement ps = conn.prepareStatement(insertQuestion)) {
                    ps.setInt(1, newTestId);
                    ps.setInt(2, paintingIds.get(i));
                    ps.setString(3, questionText);
                    ps.setString(4, allOptions.get(0));
                    ps.setString(5, allOptions.get(1));
                    ps.setString(6, allOptions.get(2));
                    ps.setString(7, allOptions.get(3));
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