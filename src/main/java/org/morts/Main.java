package org.morts;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.morts.lambdas.BoxscoreLambda;
import org.morts.procedures.AtBatWPAGenerator;
import org.morts.procedures.WinProbabilitySigmoidCoefficientGenerator;

import java.sql.SQLException;

public class Main {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) throws SQLException, ClassNotFoundException, JsonProcessingException {

//        String dto = "";
//
//        GameScorekeepingDTO gameScorekeepingDTO = objectMapper.readValue(dto, GameScorekeepingDTO.class);
//
//        System.out.println(gameScorekeepingDTO.toString());
//
//        CreateScorekeepingGameLambda createScorekeepingGameLambda = new CreateScorekeepingGameLambda();

//        try {
//            GameInfoDTO createdGameInfoDTO = createScorekeepingGameLambda.createGameInfo(gameScorekeepingDTO.getGameInfo(), gameScorekeepingDTO.getSeason().getId());
//            createScorekeepingGameLambda.createInnings(gameScorekeepingDTO.getInnings(), createdGameInfoDTO.getGameInfoId());
//
//        } catch (Exception e) {
//
//            System.out.println(e.getMessage());
//        }

//        PlayerBattedBallDataLambda playerBattedBallDataLambda = new PlayerBattedBallDataLambda();
//        var playerBattedBallDataDTO = playerBattedBallDataLambda.getPlayerBattedBallData(2, null);
//        System.out.println(playerBattedBallDataDTO.toString());

        AtBatWPAGenerator atBatWPAGenerator = new AtBatWPAGenerator();
        atBatWPAGenerator.regenerateWPAForAllAtBats();

//        BoxscoreLambda boxscoreLambda = new BoxscoreLambda();
//        var boxscore = boxscoreLambda.getBoxscore(422);
//        System.out.println(boxscore.toString());


//        ScoresheetLambda scoresheetLambda = new ScoresheetLambda();
//        var data = scoresheetLambda.getScoresheet(422);
//        System.out.println(data.toString());
    }
}
