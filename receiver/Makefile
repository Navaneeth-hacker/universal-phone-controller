CFLAGS ?= -O2 -Wall -Wextra
MINGW_CC ?= x86_64-w64-mingw32-gcc

touchport-receiver: touchport-receiver.c
	$(CC) $(CFLAGS) -o $@ $<

windows: touchport-receiver.exe

touchport-receiver.exe: touchport-receiver-win.c
	$(MINGW_CC) $(CFLAGS) -o $@ $< -lws2_32 -luser32

clean:
	rm -f touchport-receiver touchport-receiver.exe

.PHONY: clean windows
