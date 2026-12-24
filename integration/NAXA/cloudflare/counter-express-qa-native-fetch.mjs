// First static dependency of the QA wrapper, before OpenNext can patch fetch.
// Capture runtime fetch at isolate initialization, not its request/cache wrapper.
export const qaRuntimeFetch=globalThis.fetch.bind(globalThis);
