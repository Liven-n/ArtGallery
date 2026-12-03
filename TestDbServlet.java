package com.mycompany.artgallery;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "TestDbServlet", urlPatterns = {"/TestDbServlet"})
public class TestDbServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("text/html;charset=UTF-8");
        
        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head><title>Проверка БД</title></head>");
            out.println("<body>");
            
            try (Connection conn = DBConnection.getConnection()) {
                out.println("<h1>Ура! Подключение к MySQL работает.</h1>");
                out.println("<p>Соединение: " + conn.toString() + "</p>");
            } catch (Exception e) {
                out.println("<h1>Ошибка подключения!</h1>");
                out.println("<pre>" + e.getMessage() + "</pre>");
                e.printStackTrace(); // Выведет ошибку в консоль Tomcat (внизу NetBeans)
            }
            
            out.println("</body>");
            out.println("</html>");
        }
    }
}