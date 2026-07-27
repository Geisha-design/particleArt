package com.lotus.hazchemassistant.modules.searchstats.service;

import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;

public interface SearchQueryRecordingService {

    void recordPure(PureSearchRequest request, HazardDecision decision);

    void recordMixture(MixtureSearchRequest request, HazardDecision decision);
}
