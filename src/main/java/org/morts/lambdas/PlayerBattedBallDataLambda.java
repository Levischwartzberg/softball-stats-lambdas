package org.morts.lambdas;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.morts.domain.Player;
import org.morts.dto.BattedBallDataDTO;
import org.morts.dto.PlayerBattedBallDataDTO;
import org.morts.enumeration.LaunchAngleENUM;
import org.morts.enumeration.RegionENUM;
import org.morts.enumeration.ResultENUM;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PlayerBattedBallDataLambda implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {

        String playerId = event.getPathParameters().get("playerId");

        if (playerId == null) {
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(400)
                    .withBody("Missing playerId parameter");
        }

        String yearStr = null;
        if (event.getQueryStringParameters() != null) {
            yearStr = event.getQueryStringParameters().get("year");
        }

        Integer year = null;
        if (yearStr != null && !yearStr.isEmpty()) {
            try {
                year = Integer.valueOf(yearStr);
            } catch (NumberFormatException e) {
                return new APIGatewayProxyResponseEvent()
                        .withStatusCode(400)
                        .withBody("Invalid year parameter");
            }
        }

        PlayerBattedBallDataDTO playerBattedBallDataDTO;
        try {
            playerBattedBallDataDTO = getPlayerBattedBallData(
                    Integer.valueOf(playerId),
                    year
            );
        } catch (SQLException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }

        return new APIGatewayProxyResponseEvent()
                .withStatusCode(200)
                .withBody(playerBattedBallDataDTO.toString());
    }

    public PlayerBattedBallDataLambda() {
    }


    public PlayerBattedBallDataDTO getPlayerBattedBallData(Integer playerId, Integer year)
            throws SQLException, ClassNotFoundException {

        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection connection = DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);

        StringBuilder sql = new StringBuilder();

        sql.append("SELECT\n")
                .append("    bbd.result,\n")
                .append("    bbd.exit_velocity,\n")
                .append("    bbd.region,\n")
                .append("    bbd.launch_angle,\n")
                .append("    orv.runs_above_average,\n")
                .append("    bbd.first_name,\n")
                .append("    bbd.last_name,\n")
                .append("    bbd.player_id,\n")
                .append("    bbd.game_info_id\n")
                .append("FROM (\n")
                .append("    SELECT\n")
                .append("        exit_velocity,\n")
                .append("        launch_angle,\n")
                .append("        region,\n")
                .append("        p.first_name,\n")
                .append("        p.last_name,\n")
                .append("        p.player_id,\n")
                .append("        i.game_info_id,\n")
                .append("        CASE\n")
                .append("            WHEN single = 1 THEN 'SINGLE'\n")
                .append("            WHEN `double` = 1 THEN 'DOUBLE'\n")
                .append("            WHEN triple = 1 THEN 'TRIPLE'\n")
                .append("            WHEN homerun = 1 THEN 'HOMERUN'\n")
                .append("            WHEN hit = 0 THEN 'OUT'\n")
                .append("            ELSE 'unknown'\n")
                .append("        END AS result\n")
                .append("    FROM at_bats\n")
                .append("    LEFT JOIN innings i ON at_bats.inning_id = i.inning_id\n")
                .append("    LEFT JOIN players p ON at_bats.player_id = p.player_id\n");

        if (year != null) {
            sql.append("    LEFT JOIN game_info gi ON i.game_info_id = gi.game_info_id\n")
                    .append("    LEFT JOIN seasons s ON gi.season_id = s.season_id\n");
        }

        sql.append("    WHERE p.player_id = ?\n");

        if (year != null) {
            sql.append("    AND s.year = ?\n");
        }

        sql.append("    AND (\n")
                .append("        exit_velocity IS NOT NULL\n")
                .append("        OR region IS NOT NULL\n")
                .append("        OR launch_angle IS NOT NULL\n")
                .append("    )\n")
                .append(") AS bbd\n")
                .append("LEFT JOIN outcome_run_values AS orv\n")
                .append("    ON bbd.result = orv.result");

        PreparedStatement preparedStatement = connection.prepareStatement(sql.toString());

        preparedStatement.setInt(1, playerId);

        if (year != null) {
            preparedStatement.setInt(2, year);
        }

        ResultSet rs = preparedStatement.executeQuery();

        List<BattedBallDataDTO> battedBallDataDTOList = new ArrayList<>();
        while (rs.next()) {

            BattedBallDataDTO battedBallDataDTO = BattedBallDataDTO.builder()
                    .exitVelocity(rs.getInt("exit_velocity"))
                    .launchAngle(rs.getString("launch_angle") != null
                            ? LaunchAngleENUM.valueOf(rs.getString("launch_angle"))
                            : null)
                    .region(rs.getString("region") != null
                            ? RegionENUM.valueOf(rs.getString("region"))
                            : null)
                    .result(rs.getString("result") != null
                            ? ResultENUM.valueOf(rs.getString("result"))
                            : null)
                    .runsAboveAverage(rs.getDouble("runs_above_average"))
                    .player(
                            Player.builder()
                                    .firstName(rs.getString("first_name"))
                                    .lastName(rs.getString("last_name"))
                                    .id(rs.getInt("player_id"))
                                    .build()
                    )
                    .gameInfoId(rs.getInt("game_info_id"))
                    .build();

            battedBallDataDTOList.add(battedBallDataDTO);
        }


        return PlayerBattedBallDataDTO.builder()
                .playerId(playerId)
                .battedBallData(battedBallDataDTOList)
                .build();
    }
}
