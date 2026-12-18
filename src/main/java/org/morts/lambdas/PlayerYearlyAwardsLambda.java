package org.morts.lambdas;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.morts.domain.YearlyAward;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PlayerYearlyAwardsLambda implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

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

        List
                <YearlyAward> yearlyAwardList;
        try {
            yearlyAwardList = getPlayerYearlyAwards(Integer.valueOf(playerId));
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }

        return new APIGatewayProxyResponseEvent()
                .withStatusCode(200)
                .withBody(yearlyAwardList.toString());
    }

    public PlayerYearlyAwardsLambda() {
    }

    public List<YearlyAward> getPlayerYearlyAwards(Integer playerId) throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection connection = DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);

        PreparedStatement preparedStatement = connection.prepareStatement(
                "select * from yearly_awards where player_id = ?;"
        );
        preparedStatement.setInt(1, playerId);
        ResultSet resultSet = preparedStatement.executeQuery();

        List<YearlyAward> yearlyAwardList = new ArrayList<>();
        while (resultSet.next()) {
            Integer year = resultSet.getInt("year");
            String awardName = resultSet.getString("award");

            yearlyAwardList.add(YearlyAward.builder().award(awardName).year(year).playerId(playerId).build());
        }

        return yearlyAwardList;
    }
}
