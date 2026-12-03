package com.mycompany.artgallery;

import com.google.gson.Gson;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "GetTestServlet", urlPatterns = {"/api/test/get"})
public class GetTestServlet extends HttpServlet {

    private final TestDao testDao = new TestDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        
        // Читаем ID теста из URL (например, ?id=2). Если его нет, берем 1.
        String idStr = request.getParameter("id");
        int testId = 1;
        if (idStr != null && !idStr.isEmpty()) {
            try {
                testId = Integer.parseInt(idStr);
            } catch (NumberFormatException e) {
                // Если пришло что-то не то, оставляем 1
            }
        }
        
        List<Question> questions = testDao.getQuestions(testId);
        
        Gson gson = new Gson();
        response.getWriter().write(gson.toJson(questions));
    }
}