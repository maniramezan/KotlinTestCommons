// Loading Skiko's WebAssembly renderer and running real-time waits takes longer than Mocha's
// two-second default, so the browser UI tests get the budget the other targets have.
config.set({
    client: {
        mocha: {
            timeout: 60000,
        },
    },
    browserNoActivityTimeout: 120000,
});
