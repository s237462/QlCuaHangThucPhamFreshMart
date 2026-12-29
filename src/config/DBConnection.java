package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    // Đường dẫn kết nối SQL Server
    private static final String URL =
            "jdbc:sqlserver://localhost:1433;"
            + "databaseName=QLCuaHangThucPham_V2;"
            + "encrypt=true;"
            + "trustServerCertificate=true;"
            + "loginTimeout=10;";

    // Tài khoản SQL Server
    private static final String USER = "sa";

    // Nhập mật khẩu SQL Server của bạn
    private static final String PASSWORD = System.getenv("DB_PASSWORD");

    // Phương thức kết nối database
    public static Connection getConnection() throws SQLException {

        return DriverManager.getConnection(
                URL, USER, PASSWORD
        );
    }
}
