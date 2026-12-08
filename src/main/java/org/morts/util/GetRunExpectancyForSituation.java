package org.morts.util;

import java.sql.SQLException;

public class GetRunExpectancyForSituation {

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    public Double get(Boolean firstBase, Boolean secondBase, Boolean thirdBase, Integer outs) throws SQLException, ClassNotFoundException {
        if (outs == 3) {
            return 0.0;
        }

        Class.forName("com.mysql.cj.jdbc.Driver");
        java.sql.Connection connection = java.sql.DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
        java.sql.PreparedStatement preparedStatement = connection.prepareStatement("select avg_runs_after from run_expectancy_matrix\n" +
                "where first_base = ?\n" +
                "and second_base = ?\n" +
                "and third_base = ?\n" +
                "and outs = ?;");
        preparedStatement.setInt(1, firstBase ? 1 : 0);
        preparedStatement.setInt(2, secondBase ? 1 : 0);
        preparedStatement.setInt(3, thirdBase ? 1 : 0);
        preparedStatement.setInt(4, outs);
        java.sql.ResultSet resultSet = preparedStatement.executeQuery();

        Double runExpectancy = null;
        while (resultSet.next()) {
            runExpectancy = resultSet.getDouble("avg_runs_after");
        }
        connection.close();
        return runExpectancy;
    }
}
