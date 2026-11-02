const fs = require("fs");
const path = require("path");
const Module = require("module");

// Karma's config does require("webpack") from the project tree, which can load a
// different copy than karma-webpack. Source-map plugins then fail an instanceof check.
function kotlinWebpackMain() {
    const entries = [process.env.KOTLIN_TOOLING_DIR]
        .concat((process.env.NODE_PATH || "").split(path.delimiter))
        .filter(Boolean);
    const tooling = entries.find((entry) =>
        fs.existsSync(path.join(entry, "karma-webpack", "package.json")) &&
        fs.existsSync(path.join(entry, "webpack", "package.json"))
    );
    if (!tooling) {
        throw new Error("Kotlin webpack was not found on NODE_PATH");
    }
    return path.join(tooling, "webpack", "lib", "index.js");
}

const webpackMain = kotlinWebpackMain();
const originalResolve = Module._resolveFilename;
Module._resolveFilename = function (request, parent, isMain, options) {
    const fromKarmaConfig = parent && parent.filename && parent.filename.endsWith(`${path.sep}karma.conf.js`);
    if (fromKarmaConfig && request === "webpack") {
        return webpackMain;
    }
    return originalResolve.call(this, request, parent, isMain, options);
};
