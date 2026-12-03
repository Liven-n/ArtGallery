package com.mycompany.artgallery;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "FavoriteServlet", urlPatterns = {"/api/favorite"})
public class FavoriteServlet extends HttpServlet {

    private final FavoriteDao favoriteDao = new FavoriteDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("text/plain;charset=UTF-8");
        
        // Проверяем, авторизован ли пользователь (БП 1)
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.setStatus(401); // Unauthorized
            response.getWriter().write("Вы не авторизованы. Пожалуйста, войдите в систему.");
            return;
        }

        // Получаем текущего пользователя из сессии
        User user = (User) session.getAttribute("user");
        
        // Получаем ID картины из параметров запроса
        String paintingIdStr = request.getParameter("paintingId");
        if (paintingIdStr == null) {
            response.setStatus(400);
            response.getWriter().write("Не указан ID картины");
            return;
        }

        try {
            int paintingId = Integer.parseInt(paintingIdStr);
            String result = favoriteDao.addToFavorites(user.getId(), paintingId);
            
            // Отправляем ответ обратно в браузер
            response.getWriter().write(result);
            
        } catch (Exception e) {
            response.setStatus(500);
            response.getWriter().write("Ошибка сервера");
        }
    }
}