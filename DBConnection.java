package com.mycompany.artgallery;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    
    // Настройки для подключения к MySQL в AMPPS
    // Обратите внимание на порт: по умолчанию в AMPPS он 3306.
    // Если вы меняли порт в настройках AMPPS, укажите свой.
    private static final String URL = "jdbc:mysql://localhost:3306/art_gallery?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "mysql"; // Пароль, который мы только что восстановили

    static {
        try {
            // Загружаем драйвер MySQL. 
            // Если Maven скачал драйвер версии 8.x, этот класс будет найден.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("Ошибка: Драйвер MySQL не найден!");
            throw new RuntimeException("Драйвер MySQL не найден", e);
        }
    }

    /**
     * Метод для получения нового подключения к базе данных.
     * @return 
     * @throws java.sql.SQLException
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}