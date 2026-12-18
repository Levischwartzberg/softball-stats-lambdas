package org.morts.lambdas;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.morts.domain.Player;
import org.morts.dto.PlayerYearlyAward;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class YearlyPlayerAwardsLambda implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    String dbUrl = System.getenv("DB_URL");
    String dbUser = System.getenv("DB_USER");
    String dbPassword = System.getenv("DB_PASSWORD");

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        String year = event.getPathParameters().get("year");

        if (year == null) {
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(400)
                    .withBody("Missing year parameter");
        }

        List<PlayerYearlyAward> yearlyAwardList;
        try {
            yearlyAwardList = getYearlyPlayerAwards(Integer.valueOf(year));
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }

        return new APIGatewayProxyResponseEvent()
                .withStatusCode(200)
                .withBody(yearlyAwardList.toString());
    }

    public YearlyPlayerAwardsLambda() {
    }

    public List<PlayerYearlyAward> getYearlyPlayerAwards(Integer year) throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection connection = DriverManager.getConnection(this.dbUrl, this.dbUser, this.dbPassword);

        PreparedStatement preparedStatement = connection.prepareStatement("" +
                "select * from yearly_awards ya\n" +
                "         left join players p on ya.player_id = p.player_id\n" +
                "         where year = ?;"
        );
        preparedStatement.setInt(1, year);
        ResultSet resultSet = preparedStatement.executeQuery();

        List<PlayerYearlyAward> yearlyAwardList = new ArrayList<>();
        while (resultSet.next()) {
            Player player = Player.builder()
                    .firstName(resultSet.getString("first_name"))
                    .lastName(resultSet.getString("last_name"))
                    .id(resultSet.getInt("p.player_id"))
                    .build();
            String awardName = resultSet.getString("award");

            yearlyAwardList.add(PlayerYearlyAward.builder().award(awardName).year(year).player(player).build());
        }

        return yearlyAwardList;
    }
}
