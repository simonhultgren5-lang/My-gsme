# builds and tests a frozen copy, so the work can go on meanwhile
R=/home/claude/my-gsme; Q=/home/claude/snap; rm -rf $Q; mkdir -p $Q; cd $R; cp -a app web tools $Q/
cd $Q; if [ -z "$NOBUILD" ]; then
  rm -f /home/claude/web/dist18/index.html
  KEEP_JS=/home/claude/web/game.js web/build.sh /home/claude/kotlinc /home/claude/web/dist18/index.html > /home/claude/web/build.out 2>&1 || { grep -A3 "error" /home/claude/web/build.out | head -30; echo "BUILD FAILED: nothing to give out"; echo CHECKED; exit 1; }
fi; echo BUILT
cd /home/claude; check/run.sh $Q > /home/claude/t3.new 2>&1; mv t3.new t3.log; echo TESTED
cd /home/claude/web; . ./srv.sh; cd /home/claude/web; node page_audit.js; cp /home/claude/my-gsme/tools/check/{flames.js,hero_level13.json} .; node flames.js; echo CHECKED
