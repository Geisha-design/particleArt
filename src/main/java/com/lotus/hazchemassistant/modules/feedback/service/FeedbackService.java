package com.lotus.hazchemassistant.modules.feedback.service;

import com.lotus.hazchemassistant.modules.feedback.dto.FeedbackSubmitRequest;

public interface FeedbackService {

    void submit(FeedbackSubmitRequest request);
}
