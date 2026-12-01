// 앱 시작 시 (가정)
ScheduleBook myScheduleBook = new ScheduleBook(); // 팀원이 만든 데이터 저장소

// 1. 서비스 생성 (저장소 넘겨주기)
GameProcessMonitorService monitorService = new GameProcessMonitorService(myScheduleBook);

// 2. 모니터링 시작 (1분마다 돕니다)
monitorService.startMonitoring();
