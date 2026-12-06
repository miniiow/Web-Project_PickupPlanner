<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}"/>

<h1 class="page-title">이미지 등록</h1>

<c:if test="${not empty flash}">
	<section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section>
</c:if>

<c:choose>
<c:when test="${empty games}">
	<section class="panel message"><p>등록된 게임이 없습니다.</p></section>
</c:when>
<c:otherwise>

<form class="panel search-form" method="get" action="${ctx}/admin/image/list.do">
	<div class="field">
		<label for="game">게임</label>
		<select id="game" name="game" onchange="this.form.submit()">
			<c:forEach var="g" items="${games}">
				<option value="${g.id}" ${g.id == game.id ? 'selected' : ''}><c:out value="${g.name}"/></option>
			</c:forEach>
		</select>
	</div>
</form>

<section class="panel">
	<h2 class="section-title">캐릭터 이미지 한꺼번에 가져오기 <span class="hint">(이미지 있는 캐릭터 ${characterImageCount}명 / ${characterCount}명)</span></h2>
	<c:choose>
	<c:when test="${empty imageSources}">
		<p class="message">이 게임은 캐릭터 이미지 주소가 설정(/WEB-INF/import/게임코드.properties 의 image.character.url.1)에 없습니다.</p>
	</c:when>
	<c:otherwise>
		<p class="hint">캐릭터 ID로 아래 주소를 차례로 시도해 받은 이미지를 이미지 폴더에 저장합니다. 이미지의 저작권은 게임 회사에 있습니다.</p>
		<ul class="hint mono source-list">
			<c:forEach var="src" items="${imageSources}"><li><c:out value="${src}"/></li></c:forEach>
		</ul>
		<form method="post" action="${ctx}/admin/image/bulk.do" enctype="multipart/form-data" class="inline-form add-form"
			onsubmit="this.querySelector('button').disabled=true; this.querySelector('button').textContent='받는 중… (1~2분)';">
			<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
			
			<label><input type="checkbox" name="onlyMissing" value="Y" checked> 이미지가 없는 캐릭터만</label>
			<label>최대 <input type="number" name="limit" min="1" class="short" placeholder="전부">명</label>
			<button type="submit" class="button small">가져오기</button>
		</form>
	</c:otherwise>
	</c:choose>
</section>

<section class="panel">
	<h2 class="section-title">공지에서 배너 그림 가져오기</h2>
	<c:choose>
	<c:when test="${!bannerArt}">
		<p class="message">이 게임은 배너 공지 그림 주소가 설정(/WEB-INF/import/게임코드.properties 의 image.banner.*)에 없습니다.</p>
	</c:when>
	<c:otherwise>
		<p class="hint">한국 서버 게임 공지의 그림을 먼저 쓰고, 한국 공지에 없는 배너는 중국 서버 공지 그림(PRTS 위키, CC BY-NC-SA)을 씁니다.
			중국판을 쓰던 배너는 한국 공지가 올라온 뒤 다시 누르면 바뀝니다. 직접 올린 이미지는 바꾸지 않습니다.
			한국 공지는 지금 공지 중인 것만 볼 수 있으니 새 배너가 열릴 때마다 눌러 주세요. 이미지의 저작권은 게임 회사에 있습니다.</p>
		<form method="post" action="${ctx}/admin/image/bulk.do" enctype="multipart/form-data" class="inline-form add-form"
			onsubmit="this.querySelector('button').disabled=true; this.querySelector('button').textContent='받는 중…';">
			<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="type" value="banner">
			<button type="submit" class="button small">가져오기</button>
		</form>
	</c:otherwise>
	</c:choose>
</section>

<section class="panel">
	<h2 class="section-title">재화 아이콘 한꺼번에 가져오기</h2>
	<c:choose>
	<c:when test="${empty currencyImageSources}">
		<p class="message">이 게임은 재화 아이콘 주소가 설정(/WEB-INF/import/게임코드.properties 의 image.currency.url.1)에 없습니다.</p>
	</c:when>
	<c:otherwise>
		<p class="hint">재화의 외부 ID에 대응하는 파일을 아래 주소에서 받아 이미지 폴더에 저장합니다. 이미지의 저작권은 게임 회사에 있습니다.</p>
		<ul class="hint mono source-list">
			<c:forEach var="src" items="${currencyImageSources}"><li><c:out value="${src}"/></li></c:forEach>
		</ul>
		<form method="post" action="${ctx}/admin/image/bulk.do" enctype="multipart/form-data" class="inline-form add-form"
			onsubmit="this.querySelector('button').disabled=true; this.querySelector('button').textContent='받는 중…';">
			<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="type" value="currency">
			<label><input type="checkbox" name="onlyMissing" value="Y" checked> 이미지가 없는 재화만</label>
			<button type="submit" class="button small">가져오기</button>
		</form>
	</c:otherwise>
	</c:choose>
</section>

<section class="panel">
	<h2 class="section-title">이미지 올리기</h2>
	<p class="hint">게임 이미지의 저작권은 게임 회사에 있어 이미지 파일은 저장소에 올리지 않고 서버 폴더에 둡니다(DB에는 위치만 저장).
		지금 폴더: <span class="mono"><c:out value="${imageDir}"/></span> (환경 변수 PICKUP_IMAGE_DIR 로 바꿀 수 있음)<br>
		PNG, JPG, WEBP, GIF, 5MB 이하. 같은 대상에 다시 올리면 바뀝니다.</p>
	<datalist id="character-names">
		<c:forEach var="n" items="${characterNames}"><option value="${fn:escapeXml(n)}"></option></c:forEach>
	</datalist>

	<div class="upload-grid">
		<form method="post" action="${ctx}/admin/image/upload.do" enctype="multipart/form-data" class="stack-form upload-box">
			<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="type" value="character">
			<strong>캐릭터</strong> <span class="hint">(뽑기 결과에 보임, F-17)</span>
			<input type="text" name="name" list="character-names" placeholder="캐릭터 이름" required>
			<input type="file" name="file" accept="image/png,image/jpeg,image/webp,image/gif" required>
			<button type="submit" class="button small">올리기</button>
		</form>
		<form method="post" action="${ctx}/admin/image/upload.do" enctype="multipart/form-data" class="stack-form upload-box">
			<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="type" value="banner">
			<strong>배너</strong>
			<select name="id" required>
				<c:forEach var="b" items="${banners}"><option value="${b.id}"><c:out value="${b.name}"/> (#${b.id})</option></c:forEach>
			</select>
			<input type="file" name="file" accept="image/png,image/jpeg,image/webp,image/gif" required>
			<button type="submit" class="button small">올리기</button>
		</form>
		<form method="post" action="${ctx}/admin/image/upload.do" enctype="multipart/form-data" class="stack-form upload-box">
			<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="type" value="currency">
			<strong>재화</strong>
			<select name="id" required>
				<c:forEach var="c" items="${currencies}"><option value="${c.id}"><c:out value="${c.name}"/></option></c:forEach>
			</select>
			<input type="file" name="file" accept="image/png,image/jpeg,image/webp,image/gif" required>
			<button type="submit" class="button small">올리기</button>
		</form>
		<form method="post" action="${ctx}/admin/image/upload.do" enctype="multipart/form-data" class="stack-form upload-box">
			<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="type" value="game">
			<strong>게임</strong> <span class="hint">(<c:out value="${game.name}"/>)</span>
			<input type="file" name="file" accept="image/png,image/jpeg,image/webp,image/gif" required>
			<button type="submit" class="button small">올리기</button>
		</form>
	</div>
</section>

<section class="panel">
	<h2 class="section-title">등록된 이미지 <span class="hint">(${fn:length(images)}개, 캐릭터 ${characterCount}명 중)</span></h2>
	<c:choose>
	<c:when test="${empty images}">
		<p class="message">아직 등록된 이미지가 없습니다. 이미지가 없으면 화면에 기본 이미지와 이름이 보입니다(UI-006).</p>
	</c:when>
	<c:otherwise>
		<ul class="image-list">
		<c:forEach var="im" items="${images}">
			<li>
				<img src="${ctx}/image/view.do?path=${im.path()}" alt="" onerror="this.onerror=null;this.src='${ctx}/img/no-image.svg'">
				<div><span class="hint">${im.type() == 'character' ? '캐릭터' : im.type() == 'banner' ? '배너' : im.type() == 'currency' ? '재화' : '게임'}</span>
					<c:out value="${im.name()}"/></div>
				<form method="post" action="${ctx}/admin/image/remove.do" class="inline-form" onsubmit="return confirm('이미지를 지울까요?');">
					<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
					<input type="hidden" name="type" value="${im.type()}">
					<input type="hidden" name="id" value="${im.id()}">
					<button type="submit" class="button ghost small">지우기</button>
				</form>
			</li>
		</c:forEach>
		</ul>
	</c:otherwise>
	</c:choose>
</section>

</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
