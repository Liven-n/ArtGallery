package com.mycompany.artgallery;

import com.google.gson.Gson;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "FavoritesListServlet", urlPatterns = {"/api/favorites_list"})
public class FavoritesListServlet extends HttpServlet {

    private final FavoriteDao favoriteDao = new FavoriteDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json;charset=UTF-8");
        
        // Проверяем, авторизован ли пользователь
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.setStatus(401); // Не авторизован
            response.getWriter().write("{\"error\":\"Не авторизован\"}");
            return;
        }

        // Получаем пользователя и его избранное
        User user = (User) session.getAttribute("user");
        List<Painting> favorites = favoriteDao.getUserFavorites(user.getId());
        
        // Отправляем JSON
        Gson gson = new Gson();
        response.getWriter().write(gson.toJson(favorites));
    }
}