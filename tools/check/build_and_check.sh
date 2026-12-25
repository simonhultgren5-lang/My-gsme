# builds and tests a frozen copy, so the work can go on meanwhile
R=/home/claude/my-gsme; Q=/home/claude/snap; rm -rf $Q; mkdir -p $Q; cd $R; cp -a app web tools $Q/
cd $Q; [ -n "$NOBUILD" ] || KEEP_JS=/home/claude/web/game.js web/build.sh /home/claude/kotlinc /home/claude/web/dist18/index.html 2>&1 | grep -v "JAVA\|warning"; echo BUILT
cd /home/claude; check/run.sh $Q > /home/claude/t3.new 2>&1; mv t3.new t3.log; echo TESTED
cd /home/claude/web; . ./srv.sh; cd /home/claude/web; node page_audit.js; echo CHECKED
