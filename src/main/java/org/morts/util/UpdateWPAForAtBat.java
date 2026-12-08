package org.morts.util;

import java.sql.SQLException;

public class UpdateWPAForAtBat {

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    public void update(Integer atBatId, Double winProbability, Double wpa) throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        java.sql.Connection connection = java.sql.DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
        java.sql.PreparedStatement preparedStatement = connection.prepareStatement("update at_bats\n" +
                "set win_prob = ?,\n" +
                "wpa = ?\n" +
                "where at_bat_id = ?;");
        preparedStatement.setDouble(1, winProbability);
        preparedStatement.setDouble(2, wpa);
        preparedStatement.setInt(3, atBatId);
        preparedStatement.executeUpdate();
        connection.close();

    }
}
