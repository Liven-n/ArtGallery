package com.mycompany.artgallery;

import com.google.gson.Gson;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CatalogServlet", urlPatterns = {"/api/catalog"})
public class CatalogServlet extends HttpServlet {

    private final PaintingDao paintingDao = new PaintingDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Получаем параметр фильтрации из URL (например, ?genre=Пейзаж)
        String genre = request.getParameter("genre");
        
        // Получаем список картин из базы
        List<Painting> paintings = paintingDao.getPaintings(genre);

        // Настраиваем ответ как JSON
        response.setContentType("application/json;charset=UTF-8");
        
        // Превращаем список в JSON-строку с помощью Gson
        Gson gson = new Gson();
        String json = gson.toJson(paintings);
        
        response.getWriter().write(json);
    }
}