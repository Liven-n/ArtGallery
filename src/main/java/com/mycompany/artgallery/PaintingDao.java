package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class PaintingDao {
    
    // Метод для получения списка картин с учетом фильтров
    public List<Painting> getPaintings(String genreFilter) {
        List<Painting> list = new ArrayList<>();
        // Используем LEFT JOIN, чтобы получить имя художника
        String sql = "SELECT p.*, a.name AS artist_name FROM paintings p " +
                     "LEFT JOIN artists a ON p.artist_id = a.id ";
        
        // Если выбран жанр, добавляем условие WHERE
        if (genreFilter != null && !genreFilter.isEmpty()) {
            sql += "WHERE p.genre = ? ";
        }
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            if (genreFilter != null && !genreFilter.isEmpty()) {
                ps.setString(1, genreFilter);
            }
            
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