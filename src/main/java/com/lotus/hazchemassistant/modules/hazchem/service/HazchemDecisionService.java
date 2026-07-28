package com.lotus.hazchemassistant.modules.hazchem.service;

import com.lotus.hazchemassistant.modules.hazchem.dto.HazardDecision;
import com.lotus.hazchemassistant.modules.hazchem.dto.HazardCatalogMatch;
import com.lotus.hazchemassistant.modules.hazchem.dto.MixtureSearchRequest;
import com.lotus.hazchemassistant.modules.hazchem.dto.PureSearchRequest;

import java.util.List;

public interface HazchemDecisionService {

    HazardDecision searchPure(PureSearchRequest request);

    List<HazardCatalogMatch> suggestPureCatalog(String keyword);

    HazardDecision searchMixture(MixtureSearchRequest request);
}
