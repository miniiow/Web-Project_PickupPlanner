# link-helper 라이선스 안내

이 폴더(`link-helper/`)는 게임 계정 연동(F-56)에 쓰는 별도 도우미 프로그램입니다.

- 게임 서버와의 통신은 [ArkPRTS](https://github.com/thesadru/ArkPRTS)가 합니다. ArkPRTS는 **GPL-3.0** 라이선스입니다.
- 이 폴더의 코드는 ArkPRTS를 불러 쓰므로 **GPL-3.0**을 따릅니다.
- 픽업 플래너 본체(Java)는 이 도우미를 별도 프로세스로 실행하고 HTTP로만 부르며, ArkPRTS의 코드를 담고 있지 않습니다.
- ArkPRTS는 이 저장소에 넣지 않습니다. 실행하는 컴퓨터에서 `pip install arkprts`로 설치합니다.

계정 연동은 게임 회사가 공식으로 제공하는 방법이 아닙니다. 약관 위반으로 볼 수 있고 언제든 막힐 수 있는 **실험적 기능**입니다(F-55).
