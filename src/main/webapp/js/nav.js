// 머리말에서 지금 보고 있는 메뉴를 표시한다.
(function () {
	var section = function (path) {
		var parts = path.split(';')[0].split('/');
		parts.pop();
		return parts.join('/').replace(/\/gacha$/, '/banner').replace(/\/link$/, '/banner');
	};
	var here = location.pathname.split(';')[0];
	var links = Array.prototype.slice.call(document.querySelectorAll('.site-nav a'));
	var path = function (a) { return a.pathname.split(';')[0]; };
	// 같은 폴더에 메뉴가 여럿이면(저장한 계획, 통계) 주소가 같은 것을 먼저 고른다.
	var active = links.filter(function (a) { return path(a) === here; })[0]
			|| links.filter(function (a) { return section(path(a)) === section(here); })[0];
	if (active) { active.classList.add('active'); active.setAttribute('aria-current', 'page'); }
})();
