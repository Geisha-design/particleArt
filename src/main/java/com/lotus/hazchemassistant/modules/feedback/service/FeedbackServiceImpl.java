package com.lotus.hazchemassistant.modules.feedback.service;

import com.lotus.hazchemassistant.modules.feedback.dto.FeedbackSubmitRequest;
import com.lotus.hazchemassistant.modules.feedback.entity.UserFeedback;
import com.lotus.hazchemassistant.modules.feedback.mapper.UserFeedbackMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {

    private static final String SOURCE_MINIPROGRAM = "MINIPROGRAM";

    private final UserFeedbackMapper userFeedbackMapper;

    @Override
    public void submit(FeedbackSubmitRequest request) {
        UserFeedback feedback = new UserFeedback();
        feedback.setContent(request.getContent().strip());
        feedback.setContact(normalizeOptional(request.getContact()));
        feedback.setSource(SOURCE_MINIPROGRAM);
        userFeedbackMapper.insert(feedback);
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}
