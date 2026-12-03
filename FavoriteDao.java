package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class FavoriteDao {

    // Метод для добавления в избранное (из БП 7)
    public String addToFavorites(int userId, int paintingId) {
        try (Connection conn = DBConnection.getConnection()) {
            // 1. Проверяем, есть ли уже эта картина в избранном у пользователя
            String checkSql = "SELECT id FROM favorites WHERE user_id = ? AND painting_id = ?";
            try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
                checkPs.setInt(1, userId);
                checkPs.setInt(2, paintingId);
                ResultSet rs = checkPs.executeQuery();
                if (rs.next()) {
                    return "Уже в избранном";
                }
            }

            // 2. Если нет, то добавляем (INSERT)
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

    // НОВЫЙ МЕТОД: Получить список избранных картин пользователя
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