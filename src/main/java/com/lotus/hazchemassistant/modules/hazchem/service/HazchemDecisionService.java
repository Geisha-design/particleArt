package com.lotus.hazchemassistant.modules.hazchem.service;

import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;

public interface HazchemDecisionService {

    HazardDecision searchPure(PureSearchRequest request);

    HazardDecision searchMixture(MixtureSearchRequest request);
}
