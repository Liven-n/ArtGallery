package com.mycompany.artgallery;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "SubmitTestServlet", urlPatterns = {"/api/test/submit"})
public class SubmitTestServlet extends HttpServlet {

    private final TestDao testDao = new TestDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json;charset=UTF-8");
        
        try {
            HttpSession session = request.getSession(false);
            if (session == null || session.getAttribute("user") == null) {
                response.setStatus(401);
                response.getWriter().write("{\"error\":\"Не авторизован. Пожалуйста, войдите в систему заново.\"}");
                return;
            }

            User user = (User) session.getAttribute("user");
            
            // Читаем ID теста из URL
            String idStr = request.getParameter("id");
            int testId = 1;
            if (idStr != null && !idStr.isEmpty()) {
                try {
                    testId = Integer.parseInt(idStr);
                } catch (NumberFormatException e) {}
            }

            // Читаем JSON с ответами
            StringBuilder sb = new StringBuilder();
            String line;
            BufferedReader reader = request.getReader();
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }

            Gson gson = new Gson();
            Map<Integer, String> userAnswers = gson.fromJson(sb.toString(), new TypeToken<Map<Integer, String>>(){}.getType());
            
            if (userAnswers == null) {
                userAnswers = new HashMap<>();
            }

            // Считаем баллы (передаем правильный testId)
            int[] result = testDao.submitTest(user.getId(), testId, userAnswers);

            // Возвращаем результат
            response.getWriter().write("{\"score\":" + result[0] + ",\"maxScore\":" + result[1] + "}");

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(500);
            response.getWriter().write("{\"error\":\"Ошибка сервера\"}");
        }
    }
}