package com.mycompany.artgallery;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "GenerateFavTestServlet", urlPatterns = {"/api/test/generate_fav"})
public class GenerateFavTestServlet extends HttpServlet {

    private final FavoritesTestDao favoritesTestDao = new FavoritesTestDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json;charset=UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.setStatus(401);
            response.getWriter().write("{\"error\":\"Не авторизован\"}");
            return;
        }

        User user = (User) session.getAttribute("user");
        int newTestId = favoritesTestDao.generateFavoritesTest(user.getId());
        
        if (newTestId != -1) {
            response.getWriter().write("{\"status\":\"ok\", \"testId\":" + newTestId + "}");
        } else {
            response.setStatus(400);
            response.getWriter().write("{\"error\":\"Нет избранных картин или ошибка генерации\"}");
        }
    }
}