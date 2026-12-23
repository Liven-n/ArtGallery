package com.mycompany.artgallery;

import com.google.gson.Gson;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "PaintingServlet", urlPatterns = {"/api/painting"})
public class PaintingServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String idStr = request.getParameter("id");
        response.setContentType("application/json;charset=UTF-8");
        
        if (idStr == null || idStr.isEmpty()) {
            response.setStatus(400);
            response.getWriter().write("{\"error\":\"Не указан ID картины\"}");
            return;
        }

        try {
            int id = Integer.parseInt(idStr);
            String sql = "SELECT p.*, a.name AS artist_name FROM paintings p " +
                         "LEFT JOIN artists a ON p.artist_id = a.id WHERE p.id = ?";
            
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                
                ps.setInt(1, id);
                ResultSet rs = ps.executeQuery();
                
                if (rs.next()) {
                    Painting p = new Painting();
                    p.setId(rs.getInt("id"));
                    p.setTitle(rs.getString("title"));
                    p.setGenre(rs.getString("genre"));
                    p.setYearCreated(rs.getInt("year_created"));
                    p.setImageUrl(rs.getString("image_url"));
                    p.setArtistName(rs.getString("artist_name"));
                    p.setDescription(rs.getString("description")); // Получаем описание
                    
                    Gson gson = new Gson();
                    response.getWriter().write(gson.toJson(p));
                } else {
                    response.setStatus(404);
                    response.getWriter().write("{\"error\":\"Картина не найдена\"}");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(500);
            response.getWriter().write("{\"error\":\"Ошибка сервера\"}");
        }
    }
}