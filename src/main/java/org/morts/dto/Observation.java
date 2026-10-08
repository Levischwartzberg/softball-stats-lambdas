package org.morts.dto;

import com.google.gson.Gson;
import lombok.Builder;
import lombok.Value;

@Builder
public record Observation(
        double runDiff,
        double wonGame

) {

    @Override
    public String toString() {
        Gson gson = new Gson();
        return gson.toJson(this);
    }
}
