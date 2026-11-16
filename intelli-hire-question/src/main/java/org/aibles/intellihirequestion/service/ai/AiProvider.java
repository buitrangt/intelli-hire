package org.aibles.intellihirequestion.service.ai;

/**
 * One chat call to a large language model that must answer with a single JSON object.
 * Callers build the prompts and parse the JSON; implementations only do HTTP, auth and retries.
 */
public interface AiProvider {

    /** Returns the raw JSON text of the answer. Throws BaseException QUE_020 / QUE_021 / QUE_022 on failure. */
    String completeJson(String systemPrompt, String userPrompt);
}
