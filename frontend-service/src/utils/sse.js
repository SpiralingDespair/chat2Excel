const defaultDecoder = () => new TextDecoder();

/**
 * 解析服务器发送事件流（SSE），并将每个事件交给回调处理。
 * @param {ReadableStreamDefaultReader} reader - fetch Response.body.getReader()
 * @param {(eventType: string, data: string) => void} handleEvent - 每个事件触发的回调
 * @param {{ decoderFactory?: () => TextDecoder }} [options]
 */
export async function processSseStream(reader, handleEvent, options = {}) {
    if (!reader || typeof handleEvent !== 'function') return;
    const decoder = (options.decoderFactory || defaultDecoder)();
    let buffer = '';

    while (true) {
        const { done, value } = await reader.read();
        if (done) break;

        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split('\n\n');
        buffer = events.pop() || '';

        for (const rawEvent of events) {
            const trimmed = rawEvent.trim();
            if (!trimmed) continue;

            const eventMatch = trimmed.match(/event:\s*(\w+)/);
            const dataMatch = trimmed.match(/data:\s*([\s\S]+)/);
            const eventType = eventMatch ? eventMatch[1] : 'message';
            const dataStr = dataMatch ? dataMatch[1].trim() : '';

            handleEvent(eventType, dataStr);
        }
    }
}

