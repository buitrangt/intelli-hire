package org.intellihirequestion.service;

import java.util.List;
import org.intellihirequestion.dto.request.TopicRequest;
import org.intellihirequestion.dto.response.TopicResponse;
import org.intellihirequestion.dto.response.TopicTreeNode;

public interface TopicService {

    /**
     * Id of the active topic with this name (case-insensitive, trimmed); a new root topic when there is none,
     * so users can type a topic instead of picking from the list.
     */
    String resolveIdByName(String name);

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
