package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

public class StatsDao {

    public Map<String, Object> getUserStats(int userId) {
        Map<String, Object> stats = new HashMap<>();
        
        // Запрос: считаем количество попыток, средний балл и максимальный балл
        String sql = "SELECT COUNT(*) as total_attempts, AVG(score) as avg_score, MAX(score) as best_score, AVG(score * 100.0 / NULLIF(max_score, 0)) as avg_percent " +
                     "FROM attempts WHERE user_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                int attempts = rs.getInt("total_attempts");
                stats.put("attempts", attempts);
                
                if (attempts > 0) {
                    stats.put("avgScore", rs.getDouble("avg_score"));
                    stats.put("bestScore", rs.getInt("best_score"));
                    stats.put("avgPercent", rs.getDouble("avg_percent"));
                } else {
                    stats.put("avgScore", 0);
                    stats.put("bestScore", 0);
                    stats.put("message", "Пока нет данных");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            stats.put("error", "Ошибка сервера: " + e.getMessage());
        }
        return stats;
    }
}