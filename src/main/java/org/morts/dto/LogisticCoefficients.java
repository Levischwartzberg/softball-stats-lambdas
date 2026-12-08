package org.morts.dto;

import com.google.gson.Gson;
import lombok.Builder;

@Builder
public record LogisticCoefficients(
        double beta0,
        double beta1
) {

    @Override
    public String toString() {
        Gson gson = new Gson();
        return gson.toJson(this);
    }
}
