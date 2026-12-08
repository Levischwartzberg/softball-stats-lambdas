package org.morts.procedures;

import org.morts.dto.LogisticCoefficients;
import org.morts.util.*;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;

public class AtBatWPAGenerator {

    public AtBatWPAGenerator() {}

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    public void regenerateWPAForAllAtBats() throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        java.sql.Connection connection = java.sql.DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
        PreparedStatement preparedStatement = connection.prepareStatement("with opponent_runs as (\n" +
                "    select i.inning,\n" +
                "           sum(i.opponent_runs)\n" +
                "               over (partition by gi.game_info_id order by i.inning) as cumulative_opp_runs,\n" +
                "           gi.game_info_id,\n" +
                "           gi.home_away,\n" +
                "           i.inning_id,\n" +
                "           (gi.runs_for > gi.runs_against) as morts_win\n" +
                "    from innings i\n" +
                "             left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "    where gi.home_away is not null\n" +
                "),\n" +
                "     game_innings_count as (\n" +
                "         select count(*) as total_innings,\n" +
                "                gi.game_info_id\n" +
                "         from innings i\n" +
                "                  left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "         group by gi.game_info_id\n" +
                "     ),\n" +
                "     inning_at_bat_count as (\n" +
                "         select i.inning_id,\n" +
                "                count(ab.at_bat_id) as at_bat_count\n" +
                "         from innings i\n" +
                "                  left join at_bats ab on ab.inning_id = i.inning_id\n" +
                "         group by i.inning_id\n" +
                "     ),\n" +
                "     at_bat_out_counts as (\n" +
                "         select at_bat_id,\n" +
                "                count(*) as outs\n" +
                "         from at_bat_outs\n" +
                "         group by at_bat_id\n" +
                "     ),\n" +
                "     at_bat_run_counts as (\n" +
                "         select at_bat_id,\n" +
                "                count(*) as runs\n" +
                "         from at_bat_runs\n" +
                "         group by at_bat_id\n" +
                "     )\n" +
                "select distinct\n" +
                "    gi.game_info_id,\n" +
                "    gi.home_away,\n" +
                "    i.inning,\n" +
                "    ab.at_bat_id,\n" +
                "    ab.inning_index,\n" +
                "    (ab.first_base is not null)  as first_base_occupied,\n" +
                "    (ab.second_base is not null) as second_base_occupied,\n" +
                "    (ab.third_base is not null)  as third_base_occupied,\n" +
                "    sum(coalesce(aboc.outs, 0))\n" +
                "        over (\n" +
                "            partition by i.inning_id\n" +
                "            order by ab.at_bat_id\n" +
                "            ) as current_outs,\n" +
                "    sum(coalesce(abrc.runs, 0))\n" +
                "        over (\n" +
                "            partition by i.inning_id\n" +
                "            order by ab.at_bat_id\n" +
                "            ) as current_inning_runs,\n" +
                "    sum(coalesce(abrc.runs, 0))\n" +
                "        over (\n" +
                "            partition by gi.game_info_id\n" +
                "            order by ab.at_bat_id\n" +
                "            ) as current_morts_runs,\n" +
                "    case\n" +
                "        when gi.home_away = 1 then opp_runs_home.cumulative_opp_runs\n" +
                "        when gi.home_away = 0 then\n" +
                "            case\n" +
                "                when i.inning = 1 then 0\n" +
                "                else opp_runs_away.cumulative_opp_runs\n" +
                "                end\n" +
                "        end as current_opp_runs,\n" +
                "    (gic.total_innings = i.inning) as is_final_inning,\n" +
                "    (iabc.at_bat_count = ab.inning_index) as is_final_at_bat_in_inning\n" +
                "from at_bats ab\n" +
                "         left join innings i on ab.inning_id = i.inning_id\n" +
                "         left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "         left join at_bat_out_counts aboc on ab.at_bat_id = aboc.at_bat_id\n" +
                "         left join at_bat_run_counts abrc on ab.at_bat_id = abrc.at_bat_id\n" +
                "         left join opponent_runs opp_runs_home on opp_runs_home.inning_id = i.inning_id\n" +
                "         left join opponent_runs opp_runs_away on opp_runs_away.inning_id = i.inning_id - 1\n" +
                "         left join game_innings_count gic on gic.game_info_id = gi.game_info_id\n" +
                "         left join inning_at_bat_count iabc on iabc.inning_id = i.inning_id\n" +
                "where gi.home_away is not null\n" +
                "  and i.game_info_id between 448 and 453;\n");

        ResultSet rs = preparedStatement.executeQuery();

        GetAwayTeamWinExpectancy getAwayTeamWinExpectancy = new GetAwayTeamWinExpectancy();
        Double previousWinProb = getAwayTeamWinExpectancy.getAwayTeamWinExpectancy();
        while (rs.next()) {

            Boolean home =  rs.getBoolean("home_away");
            Integer inning = rs.getInt("inning");
            Integer atBatId = rs.getInt("at_bat_id");
            Boolean firstBaseOccupied = rs.getBoolean("first_base_occupied");
            Boolean secondBaseOccupied = rs.getBoolean("second_base_occupied");
            Boolean thirdBaseOccupied = rs.getBoolean("third_base_occupied");
            Integer currentOuts = rs.getInt("current_outs");
            Integer currentInningRuns = rs.getInt("current_inning_runs");
            Integer currentMortsRuns = rs.getInt("current_morts_runs");
            Integer currentOppRuns = rs.getInt("current_opp_runs");
            Boolean isFinalInning = rs.getBoolean("is_final_inning");
            boolean isFirstBatter = rs.getInt("inning_index") == 1;
            Boolean isLastBatter = rs.getBoolean("is_final_at_bat_in_inning");

            GetRunExpectancyForSituation getRunExpectancyForSituation = new GetRunExpectancyForSituation();
            GetRunDistributionForSituation getRunDistributionForSituation = new GetRunDistributionForSituation();

            if (isFinalInning && home && currentMortsRuns <= currentOppRuns) {

                if (isFirstBatter) {
                    Double previousRunDiff = currentOppRuns - currentMortsRuns - currentInningRuns - .5;
                    Map<Integer, Double> previousRunDistribution = getRunDistributionForSituation.get(false, false, false, 0);

                    previousWinProb = previousRunDistribution.entrySet().stream().filter(entry -> entry.getKey() >= previousRunDiff)
                            .mapToDouble(Map.Entry::getValue)
                            .sum() - Optional.ofNullable(previousRunDistribution.get(currentOppRuns - currentMortsRuns)).orElse(0.0).doubleValue() / 2;

                    Map<Integer, Double> currentRunDistribution = getRunDistributionForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);
                    Double currentRunDiff = currentOppRuns - currentMortsRuns - .5;

                    Double currentWinProb = currentRunDistribution.entrySet().stream().filter(entry -> entry.getKey() >= currentRunDiff)
                            .mapToDouble(Map.Entry::getValue)
                            .sum() - Optional.ofNullable(currentRunDistribution.get(currentOppRuns - currentMortsRuns)).orElse(0.0).doubleValue() / 2;

                    System.out.println("update at_bats set win_prob = " + currentWinProb + ", wpa = " + (currentWinProb - previousWinProb) + " where at_bat_id = " + atBatId + ";");

                    previousWinProb = currentWinProb;
                } else {
                    Map<Integer, Double> currentRunDistribution = getRunDistributionForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);
                    Double currentRunDiff = currentOppRuns - currentMortsRuns - .5;

                    Double currentWinProb = currentRunDistribution.entrySet().stream().filter(entry -> entry.getKey() >= currentRunDiff)
                            .mapToDouble(Map.Entry::getValue)
                            .sum() - Optional.ofNullable(currentRunDistribution.get(currentOppRuns - currentMortsRuns)).orElse(0.0).doubleValue() / 2;

                    if (currentMortsRuns == currentOppRuns && currentOuts == 3) {
                        currentWinProb = .5;
                        previousWinProb = getAwayTeamWinExpectancy.getAwayTeamWinExpectancy();
                    }
                    System.out.println("update at_bats set win_prob = " + currentWinProb + ", wpa = " + (currentWinProb - previousWinProb) + " where at_bat_id = " + atBatId + ";");

                    previousWinProb = currentWinProb;
                }

            } else {
                LogisticRegression logisticRegression = new LogisticRegression();

                if (home) {
                    LogisticCoefficients logisticCoefficients = GetSigmoidCoefficientForHalfInning.get(inning, home);

                    if (isFirstBatter) {
                        previousWinProb = logisticRegression.predict(currentMortsRuns - currentOppRuns - currentInningRuns + getRunExpectancyForSituation.get(false, false, false, 0), logisticCoefficients);
                    }

                    Double currentExpectedRuns = getRunExpectancyForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);
                    Double currentExpectedDiff = currentExpectedRuns + currentMortsRuns - currentOppRuns;

                    Double currentWinProb = null;
                    if (isFinalInning && isLastBatter) {
                        currentWinProb = 1.0;
                    } else {
                        currentWinProb = logisticRegression.predict(currentExpectedDiff, logisticCoefficients);
                    }
                    System.out.println("update at_bats set win_prob = " + currentWinProb + ", wpa = " + (currentWinProb - previousWinProb) + " where at_bat_id = " + atBatId + ";");

                    previousWinProb = currentWinProb;
                } else {
                    LogisticCoefficients logisticCoefficients = GetSigmoidCoefficientForHalfInning.get(inning, false);

                    if (isFirstBatter && inning == 1) {
                        previousWinProb = getAwayTeamWinExpectancy.getAwayTeamWinExpectancy();
                    }
                    if (isFirstBatter && inning > 1) {
                        previousWinProb = logisticRegression.predict(currentMortsRuns - currentOppRuns - currentInningRuns + getRunExpectancyForSituation.get(false, false, false, 0), logisticCoefficients);
                    }

                    Double currentExpectedRuns = getRunExpectancyForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);

                    if (currentExpectedRuns == null) {
                        System.out.println(firstBaseOccupied + ", " + secondBaseOccupied + ", " + thirdBaseOccupied + ", " + currentOuts);
                    }
                    Double currentExpectedDiff = currentExpectedRuns + currentMortsRuns - currentOppRuns;

                    Double currentWinProb = null;
                    if (isFinalInning && currentOuts == 3 && isLastBatter && (currentMortsRuns < currentOppRuns)) {
                        currentWinProb = 0.0;
                    } else {
                        currentWinProb = logisticRegression.predict(currentExpectedDiff, logisticCoefficients);
                    }
                    System.out.println("update at_bats set win_prob = " + currentWinProb + ", wpa = " + (currentWinProb - previousWinProb) + " where at_bat_id = " + atBatId + ";");

                    previousWinProb = currentWinProb;
                }
            }
        }
        connection.close();
    }

    public void generateWPAForGame(int gameInfoId) throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        java.sql.Connection connection = java.sql.DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);
        PreparedStatement preparedStatement = connection.prepareStatement("with opponent_runs as (\n" +
                "    select i.inning,\n" +
                "           sum(i.opponent_runs)\n" +
                "               over (partition by gi.game_info_id order by i.inning) as cumulative_opp_runs,\n" +
                "           gi.game_info_id,\n" +
                "           gi.home_away,\n" +
                "           i.inning_id,\n" +
                "           (gi.runs_for > gi.runs_against) as morts_win\n" +
                "    from innings i\n" +
                "             left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "    where gi.home_away is not null\n" +
                "),\n" +
                "     game_innings_count as (\n" +
                "         select count(*) as total_innings,\n" +
                "                gi.game_info_id\n" +
                "         from innings i\n" +
                "                  left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "         group by gi.game_info_id\n" +
                "     ),\n" +
                "     inning_at_bat_count as (\n" +
                "         select i.inning_id,\n" +
                "                count(ab.at_bat_id) as at_bat_count\n" +
                "         from innings i\n" +
                "                  left join at_bats ab on ab.inning_id = i.inning_id\n" +
                "         group by i.inning_id\n" +
                "     ),\n" +
                "     at_bat_out_counts as (\n" +
                "         select at_bat_id,\n" +
                "                count(*) as outs\n" +
                "         from at_bat_outs\n" +
                "         group by at_bat_id\n" +
                "     ),\n" +
                "     at_bat_run_counts as (\n" +
                "         select at_bat_id,\n" +
                "                count(*) as runs\n" +
                "         from at_bat_runs\n" +
                "         group by at_bat_id\n" +
                "     )\n" +
                "select distinct\n" +
                "    gi.game_info_id,\n" +
                "    gi.home_away,\n" +
                "    i.inning,\n" +
                "    ab.at_bat_id,\n" +
                "    ab.inning_index,\n" +
                "    (ab.first_base is not null)  as first_base_occupied,\n" +
                "    (ab.second_base is not null) as second_base_occupied,\n" +
                "    (ab.third_base is not null)  as third_base_occupied,\n" +
                "    sum(coalesce(aboc.outs, 0))\n" +
                "        over (\n" +
                "            partition by i.inning_id\n" +
                "            order by ab.at_bat_id\n" +
                "            ) as current_outs,\n" +
                "    sum(coalesce(abrc.runs, 0))\n" +
                "        over (\n" +
                "            partition by i.inning_id\n" +
                "            order by ab.at_bat_id\n" +
                "            ) as current_inning_runs,\n" +
                "    sum(coalesce(abrc.runs, 0))\n" +
                "        over (\n" +
                "            partition by gi.game_info_id\n" +
                "            order by ab.at_bat_id\n" +
                "            ) as current_morts_runs,\n" +
                "    case\n" +
                "        when gi.home_away = 1 then opp_runs_home.cumulative_opp_runs\n" +
                "        when gi.home_away = 0 then\n" +
                "            case\n" +
                "                when i.inning = 1 then 0\n" +
                "                else opp_runs_away.cumulative_opp_runs\n" +
                "                end\n" +
                "        end as current_opp_runs,\n" +
                "    (gic.total_innings = i.inning) as is_final_inning,\n" +
                "    (iabc.at_bat_count = ab.inning_index) as is_final_at_bat_in_inning\n" +
                "from at_bats ab\n" +
                "         left join innings i on ab.inning_id = i.inning_id\n" +
                "         left join game_info gi on i.game_info_id = gi.game_info_id\n" +
                "         left join at_bat_out_counts aboc on ab.at_bat_id = aboc.at_bat_id\n" +
                "         left join at_bat_run_counts abrc on ab.at_bat_id = abrc.at_bat_id\n" +
                "         left join opponent_runs opp_runs_home on opp_runs_home.inning_id = i.inning_id\n" +
                "         left join opponent_runs opp_runs_away on opp_runs_away.inning_id = i.inning_id - 1\n" +
                "         left join game_innings_count gic on gic.game_info_id = gi.game_info_id\n" +
                "         left join inning_at_bat_count iabc on iabc.inning_id = i.inning_id\n" +
                "where gi.home_away is not null\n" +
                "  and i.game_info_id = ?;");

        preparedStatement.setInt(1, gameInfoId);
        ResultSet rs = preparedStatement.executeQuery();

        GetAwayTeamWinExpectancy getAwayTeamWinExpectancy = new GetAwayTeamWinExpectancy();
        Double previousWinProb = getAwayTeamWinExpectancy.getAwayTeamWinExpectancy();
        while (rs.next()) {

            Boolean home =  rs.getBoolean("home_away");
            Integer inning = rs.getInt("inning");
            Integer atBatId = rs.getInt("at_bat_id");
            Boolean firstBaseOccupied = rs.getBoolean("first_base_occupied");
            Boolean secondBaseOccupied = rs.getBoolean("second_base_occupied");
            Boolean thirdBaseOccupied = rs.getBoolean("third_base_occupied");
            Integer currentOuts = rs.getInt("current_outs");
            Integer currentInningRuns = rs.getInt("current_inning_runs");
            Integer currentMortsRuns = rs.getInt("current_morts_runs");
            Integer currentOppRuns = rs.getInt("current_opp_runs");
            Boolean isFinalInning = rs.getBoolean("is_final_inning");
            boolean isFirstBatter = rs.getInt("inning_index") == 1;
            Boolean isLastBatter = rs.getBoolean("is_final_at_bat_in_inning");

            GetRunExpectancyForSituation getRunExpectancyForSituation = new GetRunExpectancyForSituation();
            GetRunDistributionForSituation getRunDistributionForSituation = new GetRunDistributionForSituation();
            UpdateWPAForAtBat updateWPAForAtBat = new UpdateWPAForAtBat();

            if (isFinalInning && home && currentMortsRuns <= currentOppRuns) {

                if (isFirstBatter) {
                    Double previousRunDiff = currentOppRuns - currentMortsRuns - currentInningRuns - .5;
                    Map<Integer, Double> previousRunDistribution = getRunDistributionForSituation.get(false, false, false, 0);

                    previousWinProb = previousRunDistribution.entrySet().stream().filter(entry -> entry.getKey() >= previousRunDiff)
                            .mapToDouble(Map.Entry::getValue)
                            .sum() - Optional.ofNullable(previousRunDistribution.get(currentOppRuns - currentMortsRuns)).orElse(0.0).doubleValue() / 2;

                    Map<Integer, Double> currentRunDistribution = getRunDistributionForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);
                    Double currentRunDiff = currentOppRuns - currentMortsRuns - .5;

                    Double currentWinProb = currentRunDistribution.entrySet().stream().filter(entry -> entry.getKey() >= currentRunDiff)
                            .mapToDouble(Map.Entry::getValue)
                            .sum() - Optional.ofNullable(currentRunDistribution.get(currentOppRuns - currentMortsRuns)).orElse(0.0).doubleValue() / 2;

                    updateWPAForAtBat.update(atBatId, currentWinProb, currentWinProb - previousWinProb);
                    previousWinProb = currentWinProb;
                } else {
                    Map<Integer, Double> currentRunDistribution = getRunDistributionForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);
                    Double currentRunDiff = currentOppRuns - currentMortsRuns - .5;

                    Double currentWinProb = currentRunDistribution.entrySet().stream().filter(entry -> entry.getKey() >= currentRunDiff)
                            .mapToDouble(Map.Entry::getValue)
                            .sum() - Optional.ofNullable(currentRunDistribution.get(currentOppRuns - currentMortsRuns)).orElse(0.0).doubleValue() / 2;

                    if (currentMortsRuns == currentOppRuns && currentOuts == 3) {
                        currentWinProb = .5;
                        previousWinProb = getAwayTeamWinExpectancy.getAwayTeamWinExpectancy();
                    }
                    updateWPAForAtBat.update(atBatId, currentWinProb, currentWinProb - previousWinProb);
                    previousWinProb = currentWinProb;
                }

            } else {
                LogisticRegression logisticRegression = new LogisticRegression();

                if (home) {
                    LogisticCoefficients logisticCoefficients = GetSigmoidCoefficientForHalfInning.get(inning, home);

                    if (isFirstBatter) {
                        previousWinProb = logisticRegression.predict(currentMortsRuns - currentOppRuns - currentInningRuns + getRunExpectancyForSituation.get(false, false, false, 0), logisticCoefficients);
                    }

                    Double currentExpectedRuns = getRunExpectancyForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);
                    Double currentExpectedDiff = currentExpectedRuns + currentMortsRuns - currentOppRuns;

                    Double currentWinProb = null;
                    if (isFinalInning && isLastBatter) {
                        currentWinProb = 1.0;
                    } else {
                        currentWinProb = logisticRegression.predict(currentExpectedDiff, logisticCoefficients);
                    }

                    updateWPAForAtBat.update(atBatId, currentWinProb, currentWinProb - previousWinProb);
                    previousWinProb = currentWinProb;
                } else {
                    LogisticCoefficients logisticCoefficients = GetSigmoidCoefficientForHalfInning.get(inning, false);

                    if (isFirstBatter && inning == 1) {
                        previousWinProb = getAwayTeamWinExpectancy.getAwayTeamWinExpectancy();
                    }
                    if (isFirstBatter && inning > 1) {
                        previousWinProb = logisticRegression.predict(currentMortsRuns - currentOppRuns - currentInningRuns + getRunExpectancyForSituation.get(false, false, false, 0), logisticCoefficients);
                    }

                    Double currentExpectedRuns = getRunExpectancyForSituation.get(firstBaseOccupied, secondBaseOccupied, thirdBaseOccupied, currentOuts);

                    if (currentExpectedRuns == null) {
                        System.out.println(firstBaseOccupied + ", " + secondBaseOccupied + ", " + thirdBaseOccupied + ", " + currentOuts);
                    }
                    Double currentExpectedDiff = currentExpectedRuns + currentMortsRuns - currentOppRuns;

                    Double currentWinProb = null;
                    if (isFinalInning && currentOuts == 3 && isLastBatter && (currentMortsRuns < currentOppRuns)) {
                        currentWinProb = 0.0;
                    } else {
                        currentWinProb = logisticRegression.predict(currentExpectedDiff, logisticCoefficients);
                    }
                    updateWPAForAtBat.update(atBatId, currentWinProb, currentWinProb - previousWinProb);
                    previousWinProb = currentWinProb;
                }
            }
        }
        connection.close();
    }

}
