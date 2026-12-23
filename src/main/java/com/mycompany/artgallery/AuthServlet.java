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
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && "logout".equals(request.getParameter("action"))) {
            session.invalidate();
        }
        response.sendRedirect(request.getContextPath() + "/login.html");
    }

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

            if (email == null || email.trim().isEmpty()
                    || password == null || password.isEmpty()
                    || name == null || name.trim().isEmpty()) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Заполните все поля");
                return;
            }

            String hash = BCrypt.hashpw(password, BCrypt.gensalt());
            User newUser = new User(email.trim(), hash, name.trim(), "USER");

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

            if (user != null && password != null && BCrypt.checkpw(password, user.getPasswordHash())) {
                HttpSession session = request.getSession();
                session.setAttribute("user", user);
                session.setAttribute("role", user.getRole());

                showMessagePage(response, "Вход выполнен!", "Добро пожаловать, " + user.getName() + "!",
                        "/ArtGallery/catalog.html", "Перейти в каталог", "#3498db");
            } else {
                showMessagePage(response, "Ошибка входа", "Неверный email или пароль.",
                        "/ArtGallery/login.html", "Вернуться к входу", "#e74c3c");
            }
        } else {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Неизвестное действие");
        }
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private void showMessagePage(HttpServletResponse response, String title, String message,
                                 String linkUrl, String linkText, String color) throws IOException {
        PrintWriter out = response.getWriter();
        String safeTitle = escape(title);
        String safeMessage = escape(message);
        String safeLinkText = escape(linkText);

        out.println("<!DOCTYPE html>");
        out.println("<html><head><meta charset='UTF-8'><title>" + safeTitle + "</title>");
        out.println("<style>");
        out.println("body { font-family: Arial, sans-serif; background-color: #f4f7f6; display: flex; justify-content: center; align-items: center; height: 100vh; margin: 0; }");
        out.println(".message-card { background: white; padding: 40px; border-radius: 10px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); text-align: center; max-width: 400px; }");
        out.println("h1 { color: " + color + "; margin-top: 0; }");
        out.println("p { color: #555; font-size: 18px; margin-bottom: 30px; }");
        out.println(".btn { display: inline-block; padding: 12px 24px; background-color: " + color + "; color: white; text-decoration: none; border-radius: 5px; font-weight: bold; }");
        out.println(".btn:hover { opacity: 0.9; }");
        out.println("</style></head><body>");
        out.println("<div class='message-card'>");
        out.println("<h1>" + safeTitle + "</h1>");
        out.println("<p>" + safeMessage + "</p>");
        out.println("<a href='" + linkUrl + "' class='btn'>" + safeLinkText + "</a>");
        out.println("</div></body></html>");
    }
}
