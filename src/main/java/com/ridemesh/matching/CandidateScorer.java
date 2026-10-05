package com.ridemesh.matching;

import com.ridemesh.geo.NearbyDriver;
import java.util.List;

public interface CandidateScorer {
    List<NearbyDriver> scoreAndSort(List<NearbyDriver> candidates);
}
