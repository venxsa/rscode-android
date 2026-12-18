const Module = require('module');
const make = () => {
	const target = function () {};
	return new Proxy(target, {
		get: (_, key) => (key === 'then' || typeof key === 'symbol' ? undefined : make()),
		apply: () => make(),
		construct: () => make(),
	});
};
Module._extensions['.node'] = (module) => {
	module.exports = make();
};
