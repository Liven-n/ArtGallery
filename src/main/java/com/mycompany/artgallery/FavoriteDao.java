package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class FavoriteDao {

    // Метод для добавления в избранное
    public String addToFavorites(int userId, int paintingId) {
        try (Connection conn = DBConnection.getConnection()) {
            String checkSql = "SELECT id FROM favorites WHERE user_id = ? AND painting_id = ?";
            try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
                checkPs.setInt(1, userId);
                checkPs.setInt(2, paintingId);
                ResultSet rs = checkPs.executeQuery();
                if (rs.next()) {
                    return "Уже в избранном";
                }
            }

            String insertSql = "INSERT INTO favorites (user_id, painting_id) VALUES (?, ?)";
            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                insertPs.setInt(1, userId);
                insertPs.setInt(2, paintingId);
                insertPs.executeUpdate();
                return "Добавлено в избранное";
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Ошибка сервера";
        }
    }

    // Удаление из избранного
    public String removeFromFavorites(int userId, int paintingId) {
        String sql = "DELETE FROM favorites WHERE user_id = ? AND painting_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, paintingId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                return "Удалено из избранного";
            } else {
                return "Этой картины нет в избранном";
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Ошибка сервера";
        }
    }

    // Метод для получения списка избранных картин
    public List<Painting> getUserFavorites(int userId) {
        List<Painting> list = new ArrayList<>();
        String sql = "SELECT p.*, a.name AS artist_name FROM favorites f " +
                     "JOIN paintings p ON f.painting_id = p.id " +
                     "LEFT JOIN artists a ON p.artist_id = a.id " +
                     "WHERE f.user_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Painting p = new Painting();
                p.setId(rs.getInt("id"));
                p.setTitle(rs.getString("title"));
                p.setGenre(rs.getString("genre"));
                p.setYearCreated(rs.getInt("year_created"));
                p.setImageUrl(rs.getString("image_url"));
                p.setArtistName(rs.getString("artist_name"));
                list.add(p);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}