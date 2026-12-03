package com.mycompany.artgallery;

import com.google.gson.Gson;
import java.io.IOException;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "StatsServlet", urlPatterns = {"/api/stats"})
public class StatsServlet extends HttpServlet {

    private final StatsDao statsDao = new StatsDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json;charset=UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.setStatus(401);
            response.getWriter().write("{\"error\":\"Не авторизован\"}");
            return;
        }

        User user = (User) session.getAttribute("user");
        Map<String, Object> stats = statsDao.getUserStats(user.getId());
        
        Gson gson = new Gson();
        response.getWriter().write(gson.toJson(stats));
    }
}