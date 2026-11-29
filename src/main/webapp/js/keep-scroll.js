/*
 * 스크롤 위치 고정: 폼을 보내고 같은 화면으로 돌아오면(뽑기, 저장 등) 보내기 전 위치로 돌려놓는다.
 * 화면 주소(경로)로 기억하고, 30초 안에 같은 화면으로 돌아왔을 때 한 번만 돌려놓는다.
 * 브라우저 저장소를 못 쓰는 환경이면 아무것도 하지 않는다.
 */
(function () {
	var KEY = 'pickup.keepScroll';

	function pageKey() {
		return location.pathname;
	}

	// 폼이 보내는 주소가 아니라 지금 화면을 기억한다(보낸 뒤 같은 화면으로 돌아오는 경우만 돌려놓기 위해).
	function save() {
		try {
			sessionStorage.setItem(KEY, JSON.stringify({ page: pageKey(), y: window.scrollY, at: Date.now() }));
		} catch (e) { /* 저장소를 못 쓰면 고정하지 않는다 */ }
	}

	function restore() {
		var saved;
		try {
			saved = JSON.parse(sessionStorage.getItem(KEY) || 'null');
			sessionStorage.removeItem(KEY);
		} catch (e) {
			return;
		}
		// 같은 화면으로 30초 안에 돌아왔을 때만 돌려놓는다.
		if (!saved || saved.page !== pageKey() || Date.now() - saved.at > 30000) {
			return;
		}
		if ('scrollRestoration' in history) {
			history.scrollRestoration = 'manual';
		}
		window.scrollTo(0, saved.y);
		// 이미지가 늦게 불러와져 높이가 바뀌어도 위치를 지킨다.
		window.addEventListener('load', function () { window.scrollTo(0, saved.y); });
	}

	document.addEventListener('submit', function (event) {
		var form = event.target;
		if (form && form.tagName === 'FORM' && !event.defaultPrevented) {
			save();
		}
	});
	document.addEventListener('DOMContentLoaded', restore);
})();
