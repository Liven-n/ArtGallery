package com.mycompany.artgallery;

import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;

@WebServlet(name = "AuthServlet", urlPatterns = {"/api/auth"})
public class AuthServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        String action = request.getParameter("action");

        if ("register".equals(action)) {
            String email = request.getParameter("email");
            String password = request.getParameter("password");
            String name = request.getParameter("name");

            String hash = BCrypt.hashpw(password, BCrypt.gensalt());
            User newUser = new User(email, hash, name, "USER");
            
            if (userDao.register(newUser)) {
                showMessagePage(response, "Успешная регистрация!", "Теперь вы можете войти в систему.", 
                        "/ArtGallery/login.html", "Перейти к входу", "#2ecc71");
            } else {
                showMessagePage(response, "Ошибка регистрации", "Возможно, пользователь с таким email уже существует.", 
                        "/ArtGallery/register.html", "Попробовать снова", "#e74c3c");
            }

        } else if ("login".equals(action)) {
            String email = request.getParameter("email");
            String password = request.getParameter("password");

            User user = userDao.findByEmail(email);
            
            if (user != null && BCrypt.checkpw(password, user.getPasswordHash())) {
                HttpSession session = request.getSession();
                session.setAttribute("user", user);
                session.setAttribute("role", user.getRole());
                
                showMessagePage(response, "Вход выполнен!", "Добро пожаловать, " + user.getName() + "!", 
                        "/ArtGallery/catalog.html", "Перейти в каталог", "#3498db");
            } else {
                showMessagePage(response, "Ошибка входа", "Неверный email или пароль.", 
                        "/ArtGallery/login.html", "Вернуться к входу", "#e74c3c");
            }
        }
    }

    // Вспомогательный метод для отрисовки красивых страниц-уведомлений
    private void showMessagePage(HttpServletResponse response, String title, String message, String linkUrl, String linkText, String color) throws IOException {
        PrintWriter out = response.getWriter();
        out.println("<!DOCTYPE html>");
        out.println("<html><head><meta charset='UTF-8'><title>" + title + "</title>");
        out.println("<style>");
        out.println("body { font-family: Arial, sans-serif; background-color: #f4f7f6; display: flex; justify-content: center; align-items: center; height: 100vh; margin: 0; }");
        out.println(".message-card { background: white; padding: 40px; border-radius: 10px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); text-align: center; max-width: 400px; }");
        out.println("h1 { color: " + color + "; margin-top: 0; }");
        out.println("p { color: #555; font-size: 18px; margin-bottom: 30px; }");
        out.println(".btn { display: inline-block; padding: 12px 24px; background-color: " + color + "; color: white; text-decoration: none; border-radius: 5px; font-weight: bold; }");
        out.println(".btn:hover { opacity: 0.9; }");
        out.println("</style></head><body>");
        out.println("<div class='message-card'>");
        out.println("<h1>" + title + "</h1>");
        out.println("<p>" + message + "</p>");
        out.println("<a href='" + linkUrl + "' class='btn'>" + linkText + "</a>");
        out.println("</div></body></html>");
    }
}