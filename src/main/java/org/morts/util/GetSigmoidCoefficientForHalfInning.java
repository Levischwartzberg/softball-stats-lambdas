package org.morts.util;

import org.morts.dto.LogisticCoefficients;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class GetSigmoidCoefficientForHalfInning {

    public static LogisticCoefficients get(Integer inning, Boolean home) throws SQLException, ClassNotFoundException {

        Class.forName("com.mysql.cj.jdbc.Driver");
        java.sql.Connection connection = java.sql.DriverManager.getConnection(System.getenv("DB_URL"), System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
        PreparedStatement preparedStatement = connection.prepareStatement("select * from win_prob_sigmoid_coefficients\n" +
                "where inning = ?\n" +
                "and home = ?;");
        preparedStatement.setInt(1, inning);
        preparedStatement.setInt(2, home ? 1 : 0);
        ResultSet resultSet = preparedStatement.executeQuery();

        LogisticCoefficients logisticCoefficients = null;
        while (resultSet.next()) {

            Double beta0 = resultSet.getDouble("beta0");
            Double beta1 = resultSet.getDouble("beta1");

            logisticCoefficients = new LogisticCoefficients(beta0, beta1);
        }
        connection.close();
        return logisticCoefficients;
    }
}
