config.output = config.output || {};
// Content hashes change on every rebuild. A cached composeApp.js then requests a .wasm the server no longer has.
config.output.assetModuleFilename = (pathData) => {
	const name = (pathData && pathData.filename) || "";
	return name.endsWith(".wasm") ? "[name][ext]" : "[hash][ext][query]";
};

config.devServer = config.devServer || {};
config.devServer.historyApiFallback = true;
// Cloudflare Tunnel sends a public Host. The dev server otherwise rejects it.
config.devServer.allowedHosts = "all";
config.devServer.headers = {
	"Cache-Control": "no-store",
};
// Port 0 means "use the page port". https://macweb.farabank.app has none, so the
// live-reload socket stays wss://macweb.farabank.app/ws instead of :8080.
config.devServer.client = Object.assign({}, config.devServer.client, {
	webSocketURL: {
		protocol: "auto:",
		hostname: "0.0.0.0",
		port: 0,
		pathname: "/ws",
	},
});

config.devServer.setupMiddlewares = (middlewares) => {
	const path = require("path");
	const fs = require("fs");
	const appWasm = path.join(__dirname, "kotlin", "FaraBank-composeApp.wasm");
	middlewares.push({
		name: "previous-wasm-hash",
		middleware: (req, res, next) => {
			const pathname = (req.path || req.url || "").split("?")[0];
			if (!/^\/[a-f0-9]{20}\.wasm$/.test(pathname) || !fs.existsSync(appWasm)) {
				next();
				return;
			}
			res.setHeader("Content-Type", "application/wasm");
			res.setHeader("Cache-Control", "no-store");
			fs.createReadStream(appWasm).pipe(res);
		},
	});
	return middlewares;
};
