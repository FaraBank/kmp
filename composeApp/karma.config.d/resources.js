const fs = require("fs");
const path = require("path");

function resourceTargets(start) {
    const parts = start.split(path.sep);
    if (parts.includes("wasm")) {
        return ["wasmJs", "js"];
    }
    if (parts.includes("js")) {
        return ["js", "wasmJs"];
    }
    return ["js", "wasmJs"];
}

function findComposeResources(start) {
    const targets = resourceTargets(start);
    let dir = start;
    for (let i = 0; i < 8; i++) {
        for (const target of targets) {
            const candidates = [
                path.join(dir, "processedResources", target, "main", "composeResources"),
                path.join(dir, "composeApp", "build", "processedResources", target, "main", "composeResources"),
            ];
            for (const candidate of candidates) {
                if (fs.existsSync(candidate)) {
                    return candidate;
                }
            }
        }
        const parent = path.dirname(dir);
        if (parent === dir) {
            break;
        }
        dir = parent;
    }
    throw new Error("Compose resources were not found from " + start);
}

// This file is copied into karma.conf.js, so __dirname is the Karma base path.
// Files there are served at /base/. Karma proxies are remote hosts, so they cannot serve this directory.
const resources = findComposeResources(__dirname);
const served = path.join(__dirname, "composeResources");
fs.cpSync(resources, served, { recursive: true });

const resourceFile = path.join(served, "no1.farabank.generated.resources", "values", "strings.commonMain.cvr");
if (!fs.existsSync(resourceFile)) {
    throw new Error("Compose strings were not copied to " + resourceFile);
}

config.files = config.files || [];
config.files.push({
    pattern: path.join(served, "**", "*"),
    included: false,
    served: true,
    watched: false,
    nocache: true,
});

// Kotlin/JS calls Skiko before its WASM exports exist unless the test waits for awaitSkiko.
if (config.webpack && __dirname.split(path.sep).includes("js")) {
    const loader = findSkikoReadyLoader(__dirname);
    config.webpack.module = config.webpack.module || { rules: [] };
    config.webpack.module.rules = config.webpack.module.rules || [];
    config.webpack.module.rules.push({
        test: /js-reexport-symbols\.mjs$/,
        use: [loader],
    });
    config.webpack.resolve = config.webpack.resolve || {};
    config.webpack.resolve.fallback = Object.assign({}, config.webpack.resolve.fallback, {
        os: false,
        fs: false,
        path: false,
    });
}

// GitHub-hosted runners start Chrome without a usable sandbox or a large /dev/shm.
if (process.env.CI) {
    config.customLaunchers = Object.assign({}, config.customLaunchers, {
        ChromeHeadlessCI: {
            base: "ChromeHeadless",
            flags: ["--no-sandbox", "--disable-gpu", "--disable-dev-shm-usage"],
        },
    });
    config.browsers = ["ChromeHeadlessCI"];
}

function findSkikoReadyLoader(start) {
    let dir = start;
    for (let i = 0; i < 8; i++) {
        const candidates = [
            path.join(dir, "composeApp", "karma", "skiko-ready-loader.js"),
            path.join(dir, "karma", "skiko-ready-loader.js"),
        ];
        for (const candidate of candidates) {
            if (fs.existsSync(candidate)) {
                return candidate;
            }
        }
        const parent = path.dirname(dir);
        if (parent === dir) {
            break;
        }
        dir = parent;
    }
    throw new Error("Skiko test loader was not found from " + start);
}
