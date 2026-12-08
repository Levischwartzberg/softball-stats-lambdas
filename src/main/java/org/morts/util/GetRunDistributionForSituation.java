package org.morts.util;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class GetRunDistributionForSituation {

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    public Map<Integer, Double> get(Boolean firstBase, Boolean secondBase, Boolean thirdBase, Integer outs) throws SQLException, ClassNotFoundException {

        Class.forName("com.mysql.cj.jdbc.Driver");
        java.sql.Connection connection = java.sql.DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
        java.sql.PreparedStatement preparedStatement = connection.prepareStatement("select runs_after, probability from run_distribution_matrix\n" +
                "where first_base = ?\n" +
                "and second_base = ?\n" +
                "and third_base = ?\n" +
                "and outs = ?;");
        preparedStatement.setInt(1, firstBase ? 1 : 0);
        preparedStatement.setInt(2, secondBase ? 1 : 0);
        preparedStatement.setInt(3, thirdBase ? 1 : 0);
        preparedStatement.setInt(4, outs);
        java.sql.ResultSet resultSet = preparedStatement.executeQuery();

        Map<Integer, Double> runDistribution = new HashMap<Integer, Double>();
        while (resultSet.next()) {

            Integer runsAfter = resultSet.getInt("runs_after");
            Double probability = resultSet.getDouble("probability");
            runDistribution.put(runsAfter, probability);
        }
        connection.close();
        return runDistribution;
    }
}
