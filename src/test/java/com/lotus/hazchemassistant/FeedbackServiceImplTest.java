package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.modules.feedback.dto.FeedbackSubmitRequest;
import com.lotus.hazchemassistant.modules.feedback.entity.UserFeedback;
import com.lotus.hazchemassistant.modules.feedback.mapper.UserFeedbackMapper;
import com.lotus.hazchemassistant.modules.feedback.service.FeedbackServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FeedbackServiceImplTest {

    @Test
    void submitNormalizesAndPersistsFeedback() {
        UserFeedbackMapper mapper = mock(UserFeedbackMapper.class);
        FeedbackServiceImpl service = new FeedbackServiceImpl(mapper);
        FeedbackSubmitRequest request = new FeedbackSubmitRequest();
        request.setContent("  希望增加查询示例  ");
        request.setContact("   ");

        service.submit(request);

        ArgumentCaptor<UserFeedback> captor = ArgumentCaptor.forClass(UserFeedback.class);
        verify(mapper).insert(captor.capture());
        UserFeedback feedback = captor.getValue();
        assertEquals("希望增加查询示例", feedback.getContent());
        assertNull(feedback.getContact());
        assertEquals("MINIPROGRAM", feedback.getSource());
    }
}
