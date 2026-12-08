package org.morts.util;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class GetAwayTeamWinExpectancy {

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    public Double getAwayTeamWinExpectancy() throws SQLException, ClassNotFoundException {

        Class.forName("com.mysql.cj.jdbc.Driver");
        java.sql.Connection connection = java.sql.DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
        PreparedStatement preparedStatement = connection.prepareStatement("SELECT\n" +
                "    SUM(CASE\n" +
                "            WHEN home_away = 0 AND runs_for > runs_against\n" +
                "                THEN 1\n" +
                "            ELSE 0\n" +
                "        END) +\n" +
                "    SUM(CASE\n" +
                "            WHEN home_away = 1 AND runs_for < runs_against\n" +
                "                THEN 1\n" +
                "            ELSE 0\n" +
                "        END) AS road_wins,\n" +
                "\n" +
                "    SUM(CASE\n" +
                "            WHEN runs_for <> runs_against\n" +
                "                AND home_away IS NOT NULL\n" +
                "                THEN 1\n" +
                "            ELSE 0\n" +
                "        END) AS total_games,\n" +
                "\n" +
                "    (\n" +
                "        SUM(CASE WHEN home_away = 0 AND runs_for > runs_against THEN 1 ELSE 0 END) +\n" +
                "        SUM(CASE WHEN home_away = 1 AND runs_for < runs_against THEN 1 ELSE 0 END)\n" +
                "        ) /\n" +
                "    NULLIF(\n" +
                "            SUM(CASE\n" +
                "                    WHEN runs_for <> runs_against\n" +
                "                        AND home_away IS NOT NULL\n" +
                "                        THEN 1\n" +
                "                    ELSE 0\n" +
                "                END),\n" +
                "            0\n" +
                "    ) AS road_win_pct\n" +
                "\n" +
                "FROM game_info;");
        ResultSet rs = preparedStatement.executeQuery();

        Double awayWinExpectancy = null;
        if (rs.next()) {
            awayWinExpectancy = rs.getDouble("road_win_pct");
        }

        connection.close();
        return awayWinExpectancy;
    }
}
