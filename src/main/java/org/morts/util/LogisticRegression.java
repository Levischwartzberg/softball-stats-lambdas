package org.morts.util;

import org.morts.dto.LogisticCoefficients;
import org.morts.dto.Observation;

import java.util.List;

public class LogisticRegression
{
    private static double sigmoid(double z)
    {
        return 1.0 / (1.0 + Math.exp(-z));
    }

    public static LogisticCoefficients fit(
            List<Observation> observations)
    {
        double beta0 = 0.0;
        double beta1 = 0.0;

        double learningRate = 0.001;

        int maxIterations = 100_000;

        for (int iteration = 0;
             iteration < maxIterations;
             iteration++)
        {
            double gradient0 = 0.0;
            double gradient1 = 0.0;

            for (Observation observation : observations)
            {
                double x = observation.runDiff();
                double y = observation.wonGame();

                double prediction =
                        sigmoid(beta0 + beta1 * x);

                double error =
                        prediction - y;

                gradient0 += error;
                gradient1 += error * x;
            }

            beta0 -= learningRate * gradient0;
            beta1 -= learningRate * gradient1;
        }

        return new LogisticCoefficients(
                beta0,
                beta1
        );
    }

    public static double predict(
            double runDiff,
            LogisticCoefficients coefficients)
    {
        double z =
                coefficients.beta0() +
                        coefficients.beta1() * runDiff;

        return sigmoid(z);
    }
}
