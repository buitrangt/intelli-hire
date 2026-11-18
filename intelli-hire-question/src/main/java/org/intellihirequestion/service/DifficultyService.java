package org.aibles.intellihirequestion.service;

import java.util.List;
import org.aibles.intellihirequestion.dto.request.DifficultyRequest;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;

public interface DifficultyService {

    /** Ordered by weight; cached as difficulties:all. */
    List<DifficultyResponse> list();

    DifficultyResponse get(String id);

    DifficultyResponse create(DifficultyRequest request);

    DifficultyResponse update(String id, DifficultyRequest request);

    /** Hard delete; QUE_010 while questions or study articles still use it. */
    void delete(String id);
}
