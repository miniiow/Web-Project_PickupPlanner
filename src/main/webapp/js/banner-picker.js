// 배너 선택 목록: 고르면 닫고 고른 배너를 위에 보여 준다. 이 스크립트가 없어도 선택과 전송은 된다.
(function () {
	Array.prototype.forEach.call(document.querySelectorAll('.banner-picker'), function (picker) {
		var current = picker.querySelector('.picker-current');
		var summary = picker.querySelector('summary');

		picker.addEventListener('change', function (e) {
			var content = e.target.parentNode.querySelector('.picker-content');
			current.innerHTML = content.innerHTML;
		});
		// 마우스·터치로 고르면 닫는다. 방향키로 옮길 때는 열어 둔다.
		picker.addEventListener('click', function (e) {
			if (e.detail > 0 && e.target.closest('.picker-option')) {
				setTimeout(function () { picker.open = false; }, 0);
			}
		});
		picker.addEventListener('keydown', function (e) {
			if (e.key === 'Escape' || (e.key === 'Enter' && e.target.type === 'radio')) {
				e.preventDefault();
				picker.open = false;
				summary.focus();
			}
		});
		document.addEventListener('click', function (e) {
			if (!picker.contains(e.target)) { picker.open = false; }
		});
		picker.addEventListener('toggle', function () {
			var checked = picker.querySelector('input:checked');
			if (picker.open && checked) {
				var list = picker.querySelector('.picker-list');
				list.scrollTop = checked.closest('li').offsetTop - list.clientHeight / 2;
			}
		});
	});
})();
