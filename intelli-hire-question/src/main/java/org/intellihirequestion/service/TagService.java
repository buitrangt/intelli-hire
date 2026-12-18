package org.intellihirequestion.service;

import java.util.List;
import org.intellihirequestion.dto.request.TagRequest;
import org.intellihirequestion.dto.response.TagResponse;

public interface TagService {

    /** Cached as tags:all. */
    List<TagResponse> list();

    TagResponse create(TagRequest request);

    TagResponse update(String id, TagRequest request);

    /** Hard delete; question_tags rows go with it (ON DELETE CASCADE). */
    void delete(String id);
}
