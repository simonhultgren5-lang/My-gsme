# builds and tests a frozen copy, so the work can go on meanwhile
R=/home/claude/my-gsme; Q=/home/claude/snap; rm -rf $Q; mkdir -p $Q; cd $R; cp -a app web tools $Q/
cd $Q; if [ -z "$NOBUILD" ]; then
  rm -f /home/claude/web/dist18/index.html
  KEEP_JS=/home/claude/web/game.js web/build.sh /home/claude/kotlinc /home/claude/web/dist18/index.html > /home/claude/web/build.out 2>&1 || { grep -A3 "error" /home/claude/web/build.out | head -30; echo "BUILD FAILED: nothing to give out"; echo CHECKED; exit 1; }
fi; echo BUILT
cd /home/claude; check/run.sh $Q > /home/claude/t3.new 2>&1; mv t3.new t3.log; grep -q '^OK (' t3.log && echo TESTED || { echo 'TESTS FAILED'; grep -E '^[0-9]+\) |Error:' t3.log | cut -c1-300; }
cd /home/claude/web; . ./srv.sh; cd /home/claude/web; node $Q/tools/check/names.js dist18/index.html; node page_audit.js; node $Q/tools/check/pages_upright.js hero_level13.json UP_; cp /home/claude/my-gsme/tools/check/{flames.js,hero_level13.json} .; node $Q/tools/check/every_zone.js hero_level13.json; node flames.js; for q in "320 549" "360 640" "390 780" "640 270"; do node $Q/tools/check/narrow.js hero_level13.json $q; done; echo CHECKED
