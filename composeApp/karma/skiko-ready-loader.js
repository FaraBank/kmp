module.exports = function (source) {
    return source + "\nwindow.__awaitSkiko = api.awaitSkiko;\n";
};
