package org.morts.procedures;

import org.morts.dto.LogisticCoefficients;
import org.morts.dto.Observation;
import org.morts.util.LogisticRegression;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WinProbabilitySigmoidCoefficientGenerator {

    private static Integer MAX_INNINGS = 7;

    public WinProbabilitySigmoidCoefficientGenerator() {
    }

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    public void generateSigmoidCoefficients() throws SQLException, ClassNotFoundException {

        for (int inning = 1; inning <= MAX_INNINGS; inning++) {
            LogisticCoefficients awayLogisticCoefficients = getLogisticCoefficientsByHalfInning(inning, false);

            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection connection = DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
            PreparedStatement awayCoefficientGenerator = connection.prepareStatement(
                    "insert into win_prob_sigmoid_coefficients (inning, home, beta0, beta1) values (?, ?, ?, ?)"
            );
            awayCoefficientGenerator.setInt(1, inning);
            awayCoefficientGenerator.setInt(2, 0);
            awayCoefficientGenerator.setDouble(3, awayLogisticCoefficients.beta0());
            awayCoefficientGenerator.setDouble(4, awayLogisticCoefficients.beta1());
            awayCoefficientGenerator.execute();

            if (inning != MAX_INNINGS) {
                LogisticCoefficients homeLogisticCoefficients = getLogisticCoefficientsByHalfInning(inning, true);

                PreparedStatement homeCoefficientGenerator = connection.prepareStatement(
                        "insert into win_prob_sigmoid_coefficients (inning, home, beta0, beta1) values (?, ?, ?, ?)"
                );
                homeCoefficientGenerator.setInt(1, inning);
                homeCoefficientGenerator.setInt(2, 1);
                homeCoefficientGenerator.setDouble(3, homeLogisticCoefficients.beta0());
                homeCoefficientGenerator.setDouble(4, homeLogisticCoefficients.beta1());
                homeCoefficientGenerator.execute();
            }
        }
    }

    private LogisticCoefficients getLogisticCoefficientsByHalfInning(Integer inning, Boolean home) throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection connection = DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
        PreparedStatement preparedStatement = connection.prepareStatement("select diff_by_inning.inning,\n" +
                "       diff_by_inning.away_diff,\n" +
                "       diff_by_inning.home_diff,\n" +
                "       diff_by_inning.away_win,\n" +
                "       diff_by_inning.home_win\n" +
                "from (with runs_by_inning as (\n" +
                "    with opponent_runs as (\n" +
                "        select i.inning,\n" +
                "               sum(i.opponent_runs)\n" +
                "                   over (partition by gi.game_info_id order by i.inning) as cumulative_opp_runs,\n" +
                "               gi.game_info_id,\n" +
                "               gi.home_away,\n" +
                "               i.inning_id,\n" +
                "               (gi.runs_for > gi.runs_against) as morts_win\n" +
                "        from innings i\n" +
                "                 left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "        where i.opponent_runs is not null\n" +
                "    ), morts_runs as (\n" +
                "        select distinct i.inning,\n" +
                "                        i.game_info_id,\n" +
                "                        count(abr.player_id)\n" +
                "                              over (partition by gi.game_info_id order by i.inning) as cumulative_morts_runs,\n" +
                "                        gi.home_away,\n" +
                "                        i.inning_id\n" +
                "        from at_bats ab\n" +
                "                 left join at_bat_runs abr on ab.at_bat_id = abr.at_bat_id\n" +
                "                 left join innings i on ab.inning_id = i.inning_id\n" +
                "                 left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "        where i.opponent_runs is not null\n" +
                "    )\n" +
                "    select distinct opponent_runs.game_info_id,\n" +
                "                    opponent_runs.inning,\n" +
                "                    opponent_runs.cumulative_opp_runs as opp_runs,\n" +
                "                    morts_runs.cumulative_morts_runs as morts_runs,\n" +
                "                    opponent_runs.home_away,\n" +
                "                    morts_win\n" +
                "    from opponent_runs\n" +
                "             left join morts_runs on opponent_runs.inning_id = morts_runs.inning_id\n" +
                ")\n" +
                "      select\n" +
                "          inning,\n" +
                "          case when home_away = 1 and inning = 1\n" +
                "                   then opp_runs\n" +
                "               when home_away = 1 and inning > 1\n" +
                "                   then opp_runs - lag(morts_runs) over (partition by game_info_id order by inning)\n" +
                "               when home_away = 0 and inning = 1\n" +
                "                   then morts_runs\n" +
                "               when home_away = 0 and inning > 1\n" +
                "                   then morts_runs - lag(opp_runs) over (partition by game_info_id order by inning)\n" +
                "              end as away_diff,\n" +
                "          case when home_away = 0\n" +
                "                   then opp_runs - morts_runs\n" +
                "               when home_away = 1\n" +
                "                   then morts_runs - opp_runs\n" +
                "              end as home_diff,\n" +
                "          case when home_away = 1 then (morts_win = 1) else (morts_win = 0) end as home_win,\n" +
                "          case when home_away = 0 then (morts_win = 1) else (morts_win = 0) end as away_win\n" +
                "      from runs_by_inning\n" +
                "      order by inning, away_diff, home_diff) as diff_by_inning\n" +
                "where inning = ?;");
        preparedStatement.setInt(1, inning);
        ResultSet rs = preparedStatement.executeQuery();

        List<Observation> observations = new ArrayList<>();
        while (rs.next()) {

            Observation observation = new Observation(
                    home ? rs.getDouble("home_diff") : rs.getDouble("away_diff"),
                    home ? rs.getDouble("home_win") : rs.getDouble("away_win")
            );
            observations.add(observation);
        }

        LogisticRegression logisticRegression = new LogisticRegression();
        LogisticCoefficients coefficients = logisticRegression.fit(observations);
        return coefficients;
    }
}
