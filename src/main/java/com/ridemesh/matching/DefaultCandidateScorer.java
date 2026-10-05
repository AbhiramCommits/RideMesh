package com.ridemesh.matching;

import com.ridemesh.geo.NearbyDriver;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DefaultCandidateScorer implements CandidateScorer {

    @Override
    public List<NearbyDriver> scoreAndSort(List<NearbyDriver> candidates) {
        List<NearbyDriver> sorted = new java.util.ArrayList<>(candidates);
        sorted.sort((d1, d2) -> {
            double score1 = d1.distanceMeters() - (d1.rating().doubleValue() * 50.0);
            double score2 = d2.distanceMeters() - (d2.rating().doubleValue() * 50.0);
            return Double.compare(score1, score2);
        });
        return sorted;
    }
}
