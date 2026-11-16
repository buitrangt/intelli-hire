package org.aibles.intellihirequestion.service;

import java.util.List;
import org.aibles.intellihirequestion.dto.request.TopicRequest;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.dto.response.TopicTreeNode;

public interface TopicService {

    /** Active topics; cached as topics:all. */
    List<TopicResponse> list();

    /** Active topics as a tree (a child of an inactive parent becomes a root); cached as topics:tree. */
    List<TopicTreeNode> tree();

    TopicResponse get(String id);

    TopicResponse create(TopicRequest request);

    TopicResponse update(String id, TopicRequest request);

    /** Soft delete (is_active = false); QUE_010 while active questions use it. */
    void delete(String id);
}
